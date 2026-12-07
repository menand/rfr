package io.student.rangiffler.auth;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class HiddenField {
  private final String html;
  private final String name;

  public HiddenField(String html, String name) {
    this.html = html;
    this.name = name;
  }

  public String value() {
    Matcher matcher = Pattern.compile("name=\"" + Pattern.quote(name) + "\"\\s+value=\"([^\"]+)\"").matcher(html);
    if (!matcher.find()) {
      throw new IllegalStateException("Page has no hidden " + name + " field");
    }
    return matcher.group(1);
  }
}
