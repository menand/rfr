package io.student.rangiffler.http;

import io.qameta.allure.okhttp3.AllureOkHttp3;
import java.util.Arrays;

import okhttp3.Interceptor;
import okhttp3.OkHttpClient;
import retrofit2.Retrofit;

public final class HttpClients {
  private static final OkHttpClient SHARED = new OkHttpClient.Builder()
      .addInterceptor(new AllureOkHttp3())
      .build();

  private final String baseUrl;
  private final OkHttpClient http;

  public HttpClients(String baseUrl) {
    this(baseUrl, SHARED);
  }

  public HttpClients(String baseUrl, boolean followRedirects, Interceptor... networkInterceptors) {
    this(
        baseUrl,
        Arrays.stream(networkInterceptors)
            .reduce(
                SHARED.newBuilder()
                    .followRedirects(followRedirects)
                    .followSslRedirects(followRedirects),
                OkHttpClient.Builder::addNetworkInterceptor,
                (left, right) -> left
            )
            .build()
    );
  }

  public HttpClients(String baseUrl, OkHttpClient http) {
    this.baseUrl = baseUrl;
    this.http = http;
  }

  public <T> T api(Class<T> type) {
    return new Retrofit.Builder()
        .baseUrl(baseUrl)
        .client(http)
        .addCallAdapterFactory(new ApiResponseCalls())
        .build()
        .create(type);
  }
}
