package org.example.portfoliolog.application.port.in;

import org.example.portfoliolog.domain.metrics.ErrorLogMetrics;

public interface StoreErrorLogMetricsUseCase {

  void store(ErrorLogMetrics metrics);
}
