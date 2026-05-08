package org.example.portfoliolog.application.port.in;

import org.example.portfoliolog.domain.log.LogEvent;

public interface StoreLogEventUseCase {

  void store(LogEvent logEvent);
}
