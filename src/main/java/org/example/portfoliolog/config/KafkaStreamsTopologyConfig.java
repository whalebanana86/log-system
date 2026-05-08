package org.example.portfoliolog.config;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Duration;
import java.time.Instant;
import org.apache.kafka.common.serialization.Serdes;
import org.apache.kafka.streams.KeyValue;
import org.apache.kafka.streams.StreamsBuilder;
import org.apache.kafka.streams.kstream.Consumed;
import org.apache.kafka.streams.kstream.Grouped;
import org.apache.kafka.streams.kstream.KStream;
import org.apache.kafka.streams.kstream.Materialized;
import org.apache.kafka.streams.kstream.Produced;
import org.apache.kafka.streams.kstream.TimeWindows;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.example.portfoliolog.adapter.out.kafka.JacksonSerde;
import org.example.portfoliolog.adapter.out.kafka.KafkaErrorLogMetricsPayload;
import org.example.portfoliolog.adapter.out.kafka.KafkaLogEventPayload;
import org.example.portfoliolog.adapter.out.kafka.KafkaServiceLogMetricsPayload;
import org.example.portfoliolog.domain.log.LogLevel;
import org.example.portfoliolog.domain.metrics.ServiceLogMetricsAggregate;

@Configuration
@ConditionalOnProperty(prefix = "app.logging.publisher", name = "type", havingValue = "kafka")
/**
 * 원시 로그를 분 단위 운영 지표로 변환한다.
 * 서비스별 에러율/응답시간은 메인 대시보드용이고, 에러 메시지 상위 집계는
 * 장애 원인 후보를 빠르게 좁히기 위한 보조 지표다.
 */
public class KafkaStreamsTopologyConfig {

  @Bean
  KStream<String, String> logAggregationTopology(
      StreamsBuilder streamsBuilder,
      ObjectMapper objectMapper,
      @Value("${app.logging.kafka.topic}") String inputTopic,
      @Value("${app.logging.kafka.aggregate-topic}") String serviceAggregateTopic,
      @Value("${app.logging.kafka.error-topic}") String errorAggregateTopic
  ) {
    KStream<String, String> sourceStream =
        streamsBuilder.stream(inputTopic, Consumed.with(Serdes.String(), Serdes.String()));

    // 토픽에는 문자열 JSON만 두고, 도메인 해석은 토폴로지 안에서 수행한다.
    // 이렇게 하면 생산자와 소비자가 같은 스키마를 공유해도 Kafka 자체 설정은 단순하게 유지된다.
    KStream<String, KafkaLogEventPayload> logEventStream = sourceStream
        .mapValues(value -> deserializeLogPayload(value, objectMapper))
        .filter((key, value) -> value != null);

    JacksonSerde<ServiceLogMetricsAggregate> serviceAggregateSerde =
        new JacksonSerde<>(objectMapper, ServiceLogMetricsAggregate.class);
    JacksonSerde<KafkaLogEventPayload> logEventSerde =
        new JacksonSerde<>(objectMapper, KafkaLogEventPayload.class);

    logEventStream
        .selectKey((key, value) -> value.service())
        .groupByKey(Grouped.with(Serdes.String(), logEventSerde))
        .windowedBy(TimeWindows.ofSizeWithNoGrace(Duration.ofMinutes(1)))
        .aggregate(
            ServiceLogMetricsAggregate::empty,
            (service, value, aggregate) -> aggregate.accumulate(value),
            Materialized.with(Serdes.String(), serviceAggregateSerde)
        )
        .toStream()
        .map((windowedKey, aggregate) -> KeyValue.pair(
            windowedKey.key(),
            serialize(
                new KafkaServiceLogMetricsPayload(
                    windowedKey.key(),
                    Instant.ofEpochMilli(windowedKey.window().start()),
                    Instant.ofEpochMilli(windowedKey.window().end()),
                    aggregate.totalCount(),
                    aggregate.errorCount(),
                    aggregate.errorRate(),
                    aggregate.avgDurationMs(),
                    aggregate.maxDurationMs(),
                    aggregate.slowRequestCount()
                ),
                objectMapper
            )
        ))
        .to(serviceAggregateTopic, Produced.with(Serdes.String(), Serdes.String()));

    // 에러 집계는 message 단위로 분리해서 "무슨 에러가 많이 나는가"를 바로 보게 한다.
    // traceId 같은 고카디널리티 필드는 집계 키에서 제외해야 토픽과 인덱스가 폭증하지 않는다.
    logEventStream
        .filter((key, value) -> value.level() == LogLevel.ERROR)
        .selectKey((key, value) -> value.service() + "|" + normalizeErrorMessage(value.message()))
        .groupByKey(Grouped.with(Serdes.String(), logEventSerde))
        .windowedBy(TimeWindows.ofSizeWithNoGrace(Duration.ofMinutes(1)))
        .count(Materialized.with(Serdes.String(), Serdes.Long()))
        .toStream()
        .map((windowedKey, errorCount) -> {
          String[] keyParts = windowedKey.key().split("\\|", 2);
          String service = keyParts[0];
          String errorMessage = keyParts.length > 1 ? keyParts[1] : "UNKNOWN";

          return KeyValue.pair(
              service,
              serialize(
                  new KafkaErrorLogMetricsPayload(
                      service,
                      errorMessage,
                      Instant.ofEpochMilli(windowedKey.window().start()),
                      Instant.ofEpochMilli(windowedKey.window().end()),
                      errorCount
                  ),
                  objectMapper
              )
          );
        })
        .to(errorAggregateTopic, Produced.with(Serdes.String(), Serdes.String()));

    return sourceStream;
  }

  private KafkaLogEventPayload deserializeLogPayload(String payload, ObjectMapper objectMapper) {
    try {
      return objectMapper.readValue(payload, KafkaLogEventPayload.class);
    } catch (JsonProcessingException exception) {
      throw new IllegalStateException("Kafka streams log deserialization failed", exception);
    }
  }

  private String serialize(Object value, ObjectMapper objectMapper) {
    try {
      return objectMapper.writeValueAsString(value);
    } catch (JsonProcessingException exception) {
      throw new IllegalStateException("Kafka streams aggregate serialization failed", exception);
    }
  }

  private String normalizeErrorMessage(String message) {
    if (message == null || message.isBlank()) {
      return "UNKNOWN";
    }
    return message;
  }
}
