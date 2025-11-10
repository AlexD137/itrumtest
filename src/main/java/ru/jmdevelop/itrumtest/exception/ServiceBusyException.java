package ru.jmdevelop.itrumtest.exception;

public class ServiceBusyException extends RuntimeException {
  public ServiceBusyException(String message) {
    super(message);
  }
}