package com.example.consumer.exception;

public class DownstreamServiceException extends RuntimeException {

  private final int upstreamStatus;

  public DownstreamServiceException(String message, int upstreamStatus) {
    super(message);
    this.upstreamStatus = upstreamStatus;
  }

  public int getUpstreamStatus() {
    return upstreamStatus;
  }
}

