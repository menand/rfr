package io.student.rangiffler.domain;

public record ServerMessage(String text) {
  @Override
  public String toString() {
    return text;
  }
}
