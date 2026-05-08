package org.example.portfoliolog.adapter.in.kafka;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.portfoliolog.adapter.out.kafka.KafkaErrorLogMetricsPayload;
import org.example.portfoliolog.adapter.out.kafka.KafkaServiceLogMetricsPayload;
import org.example.portfoliolog.application.port.in.StoreErrorLogMetricsUseCase;
import org.example.portfoliolog.application.port.in.StoreServiceLogMetricsUseCase;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(prefix = "app.logging.publisher", name = "type", havingValue = "kafka")
/**
 * Streams가 만든 집계 결과를 조회용 인덱스로 분리 저장한다.
 * 원시 로그와 집계 로그를 다른 인덱스로 나누면 Discover 검색과 대시보드 조회 성격을 분리할 수 있다.
 */
public class KafkaAggregateMetricsConsumer {

  private final ObjectMapper objectMapper;
  private final StoreServiceLogMetricsUseCase storeServiceLogMetricsUseCase;
  private final StoreErrorLogMetricsUseCase storeErrorLogMetricsUseCase;

  public KafkaAggregateMetricsConsumer(
      ObjectMapper objectMapper,
      StoreServiceLogMetricsUseCase storeServiceLogMetricsUseCase,
      StoreErrorLogMetricsUseCase storeErrorLogMetricsUseCase
  ) {
    this.objectMapper = objectMapper;
    this.storeServiceLogMetricsUseCase = storeServiceLogMetricsUseCase;
    this.storeErrorLogMetricsUseCase = storeErrorLogMetricsUseCase;
  }

  @KafkaListener(
      topics = "${app.logging.kafka.aggregate-topic}",
      groupId = "${app.logging.kafka.aggregate-consumer-group}-service"
  )
  public void consumeServiceMetrics(String payload) {
    try {
      KafkaServiceLogMetricsPayload metricsPayload =
          objectMapper.readValue(payload, KafkaServiceLogMetricsPayload.class);
      storeServiceLogMetricsUseCase.store(metricsPayload.toDomain());
    } catch (JsonProcessingException exception) {
      throw new IllegalStateException("Service metrics payload deserialization failed", exception);
    }
  }

  @KafkaListener(
      topics = "${app.logging.kafka.error-topic}",
      groupId = "${app.logging.kafka.aggregate-consumer-group}-error"
  )
  public void consumeErrorMetrics(String payload) {
    try {
      KafkaErrorLogMetricsPayload metricsPayload =
          objectMapper.readValue(payload, KafkaErrorLogMetricsPayload.class);
      storeErrorLogMetricsUseCase.store(metricsPayload.toDomain());
    } catch (JsonProcessingException exception) {
      throw new IllegalStateException("Error metrics payload deserialization failed", exception);
    }
  }
}
