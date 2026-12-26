package io.student.rangiffler.network;

import com.jayway.jsonpath.Configuration;
import com.jayway.jsonpath.JsonPath;
import com.jayway.jsonpath.Option;
import com.microsoft.playwright.APIResponse;
import com.microsoft.playwright.Route;
import java.util.List;
import tools.jackson.databind.json.JsonMapper;

public final class PatchedOperation implements GqlOperation {
  private final String operation;
  private final String path;
  private final Object value;

  public PatchedOperation(String operation, String path, Object value) {
    this.operation = operation;
    this.path = path;
    this.value = value;
  }

  @Override
  public void accept(Route route) {
    try {
      if (!new GqlRequest(route.request()).matches(operation)) {
        route.fallback();
        return;
      }
      APIResponse response = route.fetch();
      try {
        String patched = patch(response.body());
        route.fulfill(new Route.FulfillOptions().setResponse(response).setBody(patched));
      } finally {
        response.dispose();
      }
    } catch (RuntimeException failure) {
      try {
        route.abort();
      } catch (RuntimeException abortFailure) {
        failure.addSuppressed(abortFailure);
      }
      throw new IllegalStateException("Cannot patch " + operation + " at " + path, failure);
    }
  }

  private String patch(byte[] bytes) {
    Object body = JsonMapper.shared().readValue(bytes, Object.class);
    List<String> found = JsonPath.using(Configuration.defaultConfiguration()
            .addOptions(Option.AS_PATH_LIST, Option.SUPPRESS_EXCEPTIONS))
        .parse(body).read(path);
    if (found.isEmpty()) {
      throw new IllegalArgumentException("JSON Path matched no values");
    }
    return JsonPath.parse(body).set(path, value).jsonString();
  }
}
