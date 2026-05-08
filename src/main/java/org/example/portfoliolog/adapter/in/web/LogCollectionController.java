package org.example.portfoliolog.adapter.in.web;

import jakarta.validation.Valid;
import org.example.portfoliolog.adapter.in.web.dto.CollectLogRequest;
import org.example.portfoliolog.adapter.in.web.dto.CollectLogResponse;
import org.example.portfoliolog.application.port.in.CollectLogResult;
import org.example.portfoliolog.application.port.in.CollectLogUseCase;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/logs")
/**
 * 외부 서비스가 붙는 가장 얇은 진입점이다.
 * 검증과 유스케이스 호출만 담당해서 웹 계층 요구사항이 도메인 로직 안으로 새지 않게 유지한다.
 */
public class LogCollectionController {

  private final CollectLogUseCase collectLogUseCase;

  public LogCollectionController(CollectLogUseCase collectLogUseCase) {
    this.collectLogUseCase = collectLogUseCase;
  }

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public CollectLogResponse collect(@Valid @RequestBody CollectLogRequest request) {
    CollectLogResult result = collectLogUseCase.collect(request.toCommand());
    return new CollectLogResponse(result.eventId(), result.collectedAt(), "ACCEPTED");
  }
}
