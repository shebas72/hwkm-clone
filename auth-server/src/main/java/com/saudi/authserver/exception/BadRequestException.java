package com.saudi.authserver.exception;

public class BadRequestException extends ApiException {
  public BadRequestException(String message) {
    super(message, 400);
  }
}
