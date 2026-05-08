package org.example.portfoliolog.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.json.JsonMapper;
import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AppConfig {

  @Bean
  Clock clock() {
    // 테스트에서 시간을 고정하기 쉽도록 시스템 시계를 직접 참조하지 않는다.
    return Clock.systemUTC();
  }

  @Bean
  ObjectMapper objectMapper() {
    // Kafka, HTTP, Elasticsearch 직렬화 경계를 한 ObjectMapper로 맞춰야
    // 날짜/시간 포맷 차이로 인한 역직렬화 오류를 줄일 수 있다.
    return JsonMapper.builder()
        .findAndAddModules()
        .build();
  }
}
