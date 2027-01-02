package io.student.rangiffler.auth.client;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class CsrfToken {
  private static final Pattern FIELD = Pattern.compile("name=\"_csrf\"\\s+value=\"([^\"]+)\"");

  private final String html;

  CsrfToken(String html) {
    this.html = html;
  }

  String value() {
    Matcher matcher = FIELD.matcher(html);
    if (!matcher.find()) {
      throw new IllegalStateException("Login page has no hidden _csrf field");
    }
    return matcher.group(1);
  }
}
