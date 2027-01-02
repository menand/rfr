package io.student.rangiffler.api;

import io.student.rangiffler.config.TestConfig;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Map;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.RequestBody;
import retrofit2.Retrofit;
import tools.jackson.databind.json.JsonMapper;

public final class GraphQlClient {
  private static final GraphQlApi API = new Retrofit.Builder()
      .baseUrl(TestConfig.apiUrl() + "/")
      .client(new OkHttpClient())
      .build()
      .create(GraphQlApi.class);

  public GqlResponse execute(String accessToken, String query) {
    String json = JsonMapper.shared().writeValueAsString(Map.of("query", query));
    RequestBody body = RequestBody.create(json, MediaType.get("application/json"));
    try {
      String authorization = accessToken == null ? null : "Bearer " + accessToken;
      return new GqlResponse(API.execute(authorization, body).execute());
    } catch (IOException e) {
      throw new UncheckedIOException("POST /graphql failed", e);
    }
  }
}
