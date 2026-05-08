package org.example.portfoliolog.adapter.in.kafka;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Clock;
import org.example.portfoliolog.adapter.out.kafka.KafkaLogEventPayload;
import org.example.portfoliolog.application.port.in.StoreLogEventUseCase;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(prefix = "app.logging.publisher", name = "type", havingValue = "kafka")
/**
 * 원시 로그 토픽을 읽어 Elasticsearch 저장 유스케이스로 넘긴다.
 * 수집 API와 저장을 분리해 두면 Kafka가 순간적인 트래픽 스파이크를 흡수할 수 있다.
 */
public class KafkaLogEventConsumer {

  private final ObjectMapper objectMapper;
  private final Clock clock;
  private final StoreLogEventUseCase storeLogEventUseCase;

  public KafkaLogEventConsumer(
      ObjectMapper objectMapper,
      Clock clock,
      StoreLogEventUseCase storeLogEventUseCase
  ) {
    this.objectMapper = objectMapper;
    this.clock = clock;
    this.storeLogEventUseCase = storeLogEventUseCase;
  }

  @KafkaListener(
      topics = "${app.logging.kafka.topic}",
      groupId = "${app.logging.kafka.raw-consumer-group}"
  )
  public void consume(String payload) {
    try {
      KafkaLogEventPayload logEventPayload = objectMapper.readValue(payload, KafkaLogEventPayload.class);
      storeLogEventUseCase.store(logEventPayload.toDomain(clock));
    } catch (JsonProcessingException exception) {
      throw new IllegalStateException("Kafka payload deserialization failed", exception);
    }
  }
}
