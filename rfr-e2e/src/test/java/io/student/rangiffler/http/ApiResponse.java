package io.student.rangiffler.http;

import java.util.List;
import java.util.Optional;
import okhttp3.HttpUrl;
import okhttp3.Response;
import org.assertj.core.api.AssertProvider;

public final class ApiResponse implements AssertProvider<ApiResponseAssert> {
  private final Response raw;
  private final String content;

  ApiResponse(Response raw, String content) {
    this.raw = raw;
    this.content = content;
  }

  public HttpUrl redirect() {
    String location = raw.header("Location");
    if (raw.code() != 302 || location == null) {
      throw new IllegalStateException(this + " is not a redirect");
    }
    return raw.request().url().resolve(location);
  }

  public String body() {
    if (!raw.isSuccessful()) {
      throw new IllegalStateException(this + " is not successful: " + content);
    }
    return content;
  }

  @Override
  public ApiResponseAssert assertThat() {
    return new ApiResponseAssert(this);
  }

  @Override
  public String toString() {
    return "Response " + raw.code() + " to " + raw.request().method() + " " + raw.request().url().encodedPath();
  }

  int status() {
    return raw.code();
  }

  String content() {
    return content;
  }

  List<String> violations(OpenApiSpec spec) {
    return spec.violations(raw, content);
  }

  Optional<String> header(String name) {
    return Optional.ofNullable(raw.header(name));
  }

  Optional<HttpUrl> location() {
    return header("Location").map(location -> raw.request().url().resolve(location));
  }
}
