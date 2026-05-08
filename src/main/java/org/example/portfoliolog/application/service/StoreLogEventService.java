package org.example.portfoliolog.application.service;

import org.example.portfoliolog.application.port.in.StoreLogEventUseCase;
import org.example.portfoliolog.application.port.out.LogEventStore;
import org.example.portfoliolog.domain.log.LogEvent;
import org.springframework.stereotype.Service;

@Service
/**
 * 저장 유스케이스를 별도 서비스로 두어, Kafka 소비자와 저장소 구현을 직접 결합하지 않는다.
 * 덕분에 저장소를 인메모리에서 Elasticsearch로 바꿔도 진입 어댑터는 변하지 않는다.
 */
public class StoreLogEventService implements StoreLogEventUseCase {

  private final LogEventStore logEventStore;

  public StoreLogEventService(LogEventStore logEventStore) {
    this.logEventStore = logEventStore;
  }

  @Override
  public void store(LogEvent logEvent) {
    logEventStore.save(logEvent);
  }
}
