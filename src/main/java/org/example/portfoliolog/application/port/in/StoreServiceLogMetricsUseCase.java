package org.example.portfoliolog.application.port.in;

import org.example.portfoliolog.domain.metrics.ServiceLogMetrics;

public interface StoreServiceLogMetricsUseCase {

  void store(ServiceLogMetrics metrics);
}
