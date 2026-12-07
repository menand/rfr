package io.student.rangiffler.http;

import java.io.IOException;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import okhttp3.Cookie;
import okhttp3.CookieJar;
import okhttp3.Interceptor;
import okhttp3.Request;
import okhttp3.Response;

public final class TaggedCookies implements Interceptor {
  @Override
  public Response intercept(Chain chain) throws IOException {
    Request request = chain.request();
    CookieJar jar = Optional.ofNullable(request.tag(CookieJar.class)).orElse(CookieJar.NO_COOKIES);
    List<Cookie> cookies = jar.loadForRequest(request.url());
    Response response = chain.proceed(cookies.isEmpty() ? request : request.newBuilder()
        .header("Cookie", cookies.stream().map(cookie -> cookie.name() + "=" + cookie.value()).collect(Collectors.joining("; ")))
        .build());
    jar.saveFromResponse(request.url(), Cookie.parseAll(request.url(), response.headers()));
    return response;
  }
}
