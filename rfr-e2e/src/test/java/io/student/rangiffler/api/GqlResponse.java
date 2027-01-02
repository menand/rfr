package io.student.rangiffler.api;

import java.io.IOException;
import java.util.Optional;
import okhttp3.ResponseBody;
import retrofit2.Response;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

public final class GqlResponse {
  private final int status;
  private final String challenge;
  private final JsonNode json;

  GqlResponse(Response<ResponseBody> response) throws IOException {
    status = response.code();
    challenge = Optional.ofNullable(response.headers().get("WWW-Authenticate")).orElse("");
    try (ResponseBody body = response.body(); ResponseBody error = response.errorBody()) {
      json = body == null ? JsonMapper.shared().missingNode() : JsonMapper.shared().readTree(body.bytes());
    }
  }

  public int status() {
    return status;
  }

  public String wwwAuthenticate() {
    return challenge;
  }

  public Optional<String> classification() {
    return Optional.ofNullable(json.at("/errors/0/extensions/classification").stringValue());
  }

  public boolean hasErrors() {
    return !json.path("errors").isEmpty();
  }

  public JsonNode data() {
    return json.path("data");
  }
}
