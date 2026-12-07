package io.student.rangiffler.auth;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class CsrfToken {
  private static final Pattern FIELD = Pattern.compile("name=\"_csrf\"\\s+value=\"([^\"]+)\"");

  private final String html;

  public CsrfToken(String html) {
    this.html = html;
  }

  public String value() {
    Matcher matcher = FIELD.matcher(html);
    if (!matcher.find()) {
      throw new IllegalStateException("Login page has no hidden _csrf field");
    }
    return matcher.group(1);
  }
}
