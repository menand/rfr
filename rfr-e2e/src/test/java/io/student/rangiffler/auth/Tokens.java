package io.student.rangiffler.auth;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

public final class Tokens {
  private final JsonNode json;

  public Tokens(String json) {
    this(JsonMapper.shared().readTree(json));
  }

  private Tokens(JsonNode json) {
    this.json = json;
  }

  public String accessToken() {
    return field("access_token");
  }

  public String idToken() {
    return field("id_token");
  }

  @Override
  public String toString() {
    return "Tokens[accessToken=<redacted>, idToken=<redacted>]";
  }

  private String field(String name) {
    return json.required(name).asString();
  }
}
