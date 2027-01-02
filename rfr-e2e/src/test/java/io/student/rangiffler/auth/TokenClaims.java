package io.student.rangiffler.auth;

import java.time.Duration;
import java.util.Base64;
import java.util.List;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

public final class TokenClaims {
  private final JsonNode payload;

  public TokenClaims(String token) {
    String[] parts = token.split("\\.", -1);
    if (parts.length != 3) {
      throw new IllegalStateException("Expected three JWT parts, got " + parts.length);
    }
    try {
      payload = JsonMapper.shared().readTree(Base64.getUrlDecoder().decode(parts[1]));
    } catch (IllegalArgumentException | JacksonException invalid) {
      throw new IllegalStateException("Invalid JWT payload");
    }
  }

  public String subject() {
    return payload.required("sub").asString();
  }

  public List<String> audience() {
    JsonNode aud = payload.required("aud");
    return aud.isString() ? List.of(aud.asString()) : aud.valueStream().map(JsonNode::asString).toList();
  }

  public List<String> authorities() {
    return payload.path("authorities").valueStream().map(JsonNode::asString).toList();
  }

  public boolean hasAuthorities() {
    return payload.has("authorities");
  }

  public Duration lifetime() {
    return Duration.ofSeconds(payload.required("exp").asLong() - payload.required("iat").asLong());
  }
}
