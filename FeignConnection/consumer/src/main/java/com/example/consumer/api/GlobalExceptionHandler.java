package com.example.consumer.api;

import com.example.consumer.exception.DownstreamServiceException;
import feign.FeignException;
import feign.RetryableException;
import jakarta.servlet.http.HttpServletRequest;
import java.time.Instant;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

  @ExceptionHandler(DownstreamServiceException.class)
  public ResponseEntity<ErrorResponse> handleDownstreamService(
      DownstreamServiceException ex,
      HttpServletRequest request
  ) {
    return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(new ErrorResponse(
        Instant.now(),
        "DOWNSTREAM_ERROR",
        ex.getMessage(),
        request.getRequestURI(),
        ex.getUpstreamStatus()
    ));
  }

  @ExceptionHandler(RetryableException.class)
  public ResponseEntity<ErrorResponse> handleRetryable(
      RetryableException ex,
      HttpServletRequest request
  ) {
    return ResponseEntity.status(HttpStatus.GATEWAY_TIMEOUT).body(new ErrorResponse(
        Instant.now(),
        "DOWNSTREAM_TIMEOUT_OR_UNAVAILABLE",
        ex.getMessage(),
        request.getRequestURI(),
        ex.status()
    ));
  }

  @ExceptionHandler(FeignException.class)
  public ResponseEntity<ErrorResponse> handleFeign(
      FeignException ex,
      HttpServletRequest request
  ) {
    return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(new ErrorResponse(
        Instant.now(),
        "FEIGN_CLIENT_ERROR",
        ex.getMessage(),
        request.getRequestURI(),
        ex.status()
    ));
  }

  @ExceptionHandler(Exception.class)
  public ResponseEntity<ErrorResponse> handleUnexpected(
      Exception ex,
      HttpServletRequest request
  ) {
    return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(new ErrorResponse(
        Instant.now(),
        "INTERNAL_ERROR",
        ex.getMessage(),
        request.getRequestURI(),
        null
    ));
  }
}

