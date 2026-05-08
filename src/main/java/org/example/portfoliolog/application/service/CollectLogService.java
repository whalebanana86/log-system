package org.example.portfoliolog.application.service;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;
import org.example.portfoliolog.application.port.in.CollectLogCommand;
import org.example.portfoliolog.application.port.in.CollectLogResult;
import org.example.portfoliolog.application.port.in.CollectLogUseCase;
import org.example.portfoliolog.application.port.out.LogEventPublisher;
import org.example.portfoliolog.domain.log.LogEvent;
import org.springframework.stereotype.Service;

@Service
/**
 * HTTP 수집 요청을 도메인 이벤트로 정규화한 뒤 바로 Kafka로 넘긴다.
 * 저장 책임을 여기 두지 않는 이유는 수집 지연을 최소화하고, 이후 저장소 교체를
 * 유스케이스 변경 없이 어댑터 수준에서 처리하기 위해서다.
 */
public class CollectLogService implements CollectLogUseCase {

  private final LogEventPublisher logEventPublisher;
  private final Clock clock;

  public CollectLogService(
      LogEventPublisher logEventPublisher,
      Clock clock
  ) {
    this.logEventPublisher = logEventPublisher;
    this.clock = clock;
  }

  @Override
  public CollectLogResult collect(CollectLogCommand command) {
    Instant collectedAt = Instant.now(clock);

    // 수집 시각을 별도로 남겨 두면 서비스가 보낸 원본 timestamp와
    // 실제 파이프라인 진입 시각을 구분할 수 있어 지연 분석에 유리하다.
    LogEvent logEvent = new LogEvent(
        UUID.randomUUID().toString(),
        command.timestamp(),
        command.service(),
        command.method(),
        command.version(),
        command.level(),
        command.message(),
        command.traceId(),
        command.spanId(),
        command.host(),
        command.environment(),
        command.statusCode(),
        command.durationMs(),
        command.path(),
        command.metadata(),
        collectedAt
    );

    logEventPublisher.publish(logEvent);

    return new CollectLogResult(logEvent.eventId(), collectedAt);
  }
}
