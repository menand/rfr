package io.student.rangiffler.domain;

import java.util.Locale;

public enum Authority {
  READ, WRITE;

  @Override
  public String toString() {
    return name().toLowerCase(Locale.ROOT);
  }
}
