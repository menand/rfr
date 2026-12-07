package io.student.rangiffler.http;

import com.jayway.jsonpath.JsonPath;
import com.jayway.jsonpath.JsonPathException;
import java.util.Objects;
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
}
