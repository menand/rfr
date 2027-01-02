package io.student.rangiffler.http;

import io.qameta.allure.okhttp3.AllureOkHttp3;
import java.util.Arrays;
import java.util.List;

import okhttp3.Interceptor;
import okhttp3.OkHttpClient;
import retrofit2.Retrofit;

public final class HttpClients {
  private static final AllureOkHttp3 ALLURE = new AllureOkHttp3().configureHttpExchange(exchange -> exchange
      .setMaxBodySize(0)
      .redactHeaders(List.of("Authorization", "Location", "Cookie", "Set-Cookie"))
      .redactFormParameters(List.of("password", "passwordSubmit", "_csrf", "code", "code_verifier", "token")));
  private static final OkHttpClient SHARED = new OkHttpClient.Builder()
      .addInterceptor(chain -> chain.request().url().queryParameter("id_token_hint") == null
          ? ALLURE.intercept(chain)
          : chain.proceed(chain.request()))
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
