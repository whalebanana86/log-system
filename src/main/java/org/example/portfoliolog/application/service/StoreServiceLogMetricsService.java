package org.example.portfoliolog.application.service;

import org.example.portfoliolog.application.port.in.StoreServiceLogMetricsUseCase;
import org.example.portfoliolog.application.port.out.ServiceLogMetricsStore;
import org.example.portfoliolog.domain.metrics.ServiceLogMetrics;
import org.springframework.stereotype.Service;

@Service
public class StoreServiceLogMetricsService implements StoreServiceLogMetricsUseCase {

  private final ServiceLogMetricsStore serviceLogMetricsStore;

  public StoreServiceLogMetricsService(ServiceLogMetricsStore serviceLogMetricsStore) {
    this.serviceLogMetricsStore = serviceLogMetricsStore;
  }

  @Override
  public void store(ServiceLogMetrics metrics) {
    serviceLogMetricsStore.save(metrics);
  }
}
