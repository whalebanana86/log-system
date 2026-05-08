package org.example.portfoliolog.application.service;

import org.example.portfoliolog.application.port.in.StoreErrorLogMetricsUseCase;
import org.example.portfoliolog.application.port.out.ErrorLogMetricsStore;
import org.example.portfoliolog.domain.metrics.ErrorLogMetrics;
import org.springframework.stereotype.Service;

@Service
public class StoreErrorLogMetricsService implements StoreErrorLogMetricsUseCase {

  private final ErrorLogMetricsStore errorLogMetricsStore;

  public StoreErrorLogMetricsService(ErrorLogMetricsStore errorLogMetricsStore) {
    this.errorLogMetricsStore = errorLogMetricsStore;
  }

  @Override
  public void store(ErrorLogMetrics metrics) {
    errorLogMetricsStore.save(metrics);
  }
}
