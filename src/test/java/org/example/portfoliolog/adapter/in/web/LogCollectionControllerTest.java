package org.example.portfoliolog.adapter.in.web;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import org.example.portfoliolog.application.port.in.CollectLogResult;
import org.example.portfoliolog.application.port.in.CollectLogUseCase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

class LogCollectionControllerTest {

  private MockMvc mockMvc;

  @BeforeEach
  void setUp() {
    CollectLogUseCase useCase = command -> new CollectLogResult(
        "event-123",
        Instant.parse("2026-04-16T10:15:31Z")
    );

    LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
    validator.afterPropertiesSet();

    mockMvc = MockMvcBuilders.standaloneSetup(new LogCollectionController(useCase))
        .setMessageConverters(new JacksonJsonHttpMessageConverter())
        .setValidator(validator)
        .build();
  }

  @Test
  void collectShouldReturnCreated() throws Exception {
    mockMvc.perform(post("/api/v1/logs")
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                {
                  "timestamp": "2026-04-16T10:15:30Z",
                  "service": "order-api",
                  "method": "POST",
                  "version": "1.0.0",
                  "level": "ERROR",
                  "message": "Order creation failed",
                  "traceId": "trace-123",
                  "spanId": "span-456",
                  "host": "order-api-1",
                  "environment": "prod",
                  "statusCode": 500,
                  "durationMs": 1820,
                  "path": "/orders",
                  "metadata": {
                    "region": "ap-northeast-2"
                  }
                }
                """))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.eventId").isNotEmpty())
        .andExpect(jsonPath("$.status").value("ACCEPTED"));
  }

  @Test
  void collectShouldRejectInvalidRequest() throws Exception {
    mockMvc.perform(post("/api/v1/logs")
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                {
                  "message": "missing fields"
                }
                """))
        .andExpect(status().isBadRequest());
  }
}
