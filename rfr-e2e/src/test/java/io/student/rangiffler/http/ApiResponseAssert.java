package io.student.rangiffler.http;

import com.jayway.jsonpath.JsonPath;
import com.jayway.jsonpath.JsonPathException;
import java.util.List;
import java.util.Objects;
import okhttp3.HttpUrl;
import org.assertj.core.api.AbstractAssert;

public final class ApiResponseAssert extends AbstractAssert<ApiResponseAssert, ApiResponse> {
  ApiResponseAssert(ApiResponse actual) {
    super(actual, ApiResponseAssert.class);
  }

  public ApiResponseAssert hasStatus(int expected) {
    isNotNull();
    if (actual.status() != expected) {
      failWithMessage("Expected %s to have status %d, body: %s", actual, expected, actual.content());
    }
    return this;
  }

  public ApiResponseAssert hasJsonPath(String path, Object expected) {
    isNotNull();
    try {
      Object value = JsonPath.read(actual.content(), path);
      if (!Objects.equals(value, expected)) {
        failWithMessage("Expected %s to have %s at %s but was %s, body: %s", actual, expected, path, value, actual.content());
      }
    } catch (JsonPathException e) {
      failWithMessage("Expected %s to have JSON path %s, body: %s", actual, path, actual.content());
    }
    return this;
  }

  public ApiResponseAssert redirectsTo(String url) {
    isNotNull();
    if (actual.status() != 302 || actual.location().filter(HttpUrl.get(url)::equals).isEmpty()) {
      failWithMessage("Expected %s to redirect to %s but Location was %s", actual, url, location());
    }
    return this;
  }

  public ApiResponseAssert hasLocationParameter(String name, String expected) {
    isNotNull();
    if (actual.location().map(location -> location.queryParameter(name)).filter(expected::equals).isEmpty()) {
      failWithMessage("Expected %s to redirect with %s=%s but Location was %s", actual, name, expected, location());
    }
    return this;
  }

  public ApiResponseAssert hasHeaderContaining(String name, String fragment) {
    isNotNull();
    if (actual.header(name).filter(value -> value.contains(fragment)).isEmpty()) {
      failWithMessage("Expected %s to have header %s containing %s but was %s", actual, name, fragment, actual.header(name).orElse("absent"));
    }
    return this;
  }

  public ApiResponseAssert hasBodyContaining(String fragment) {
    isNotNull();
    if (!actual.content().contains(fragment)) {
      failWithMessage("Expected %s to have body containing %s, body: %s", actual, fragment, actual.content());
    }
    return this;
  }

  public ApiResponseAssert matchesSpec(OpenApiSpec spec) {
    isNotNull();
    List<String> violations = actual.violations(spec);
    if (!violations.isEmpty()) {
      failWithMessage("Expected %s to match OpenAPI spec %s but: %s, body: %s", actual, spec, String.join("; ", violations), actual.content());
    }
    return this;
  }

  private String location() {
    return actual.header("Location").orElse("absent");
  }
}
