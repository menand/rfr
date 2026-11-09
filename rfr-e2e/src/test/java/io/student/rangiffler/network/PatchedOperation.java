package io.student.rangiffler.network;

import com.jayway.jsonpath.Configuration;
import com.jayway.jsonpath.JsonPath;
import com.jayway.jsonpath.Option;
import com.microsoft.playwright.APIResponse;
import com.microsoft.playwright.Route;
import java.util.List;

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
    if (new GqlRequest(route.request()).matches(operation)) {
      APIResponse response = route.fetch();
      String body = response.text();
      List<String> found = JsonPath.using(Configuration.defaultConfiguration()
              .addOptions(Option.AS_PATH_LIST, Option.SUPPRESS_EXCEPTIONS))
          .parse(body)
          .read(path);
      if (found == null || found.isEmpty()) {
        route.abort();
        throw new IllegalStateException(
            "Path " + path + " found nothing in the response of GraphQL operation " + operation + ", so it was not patched");
      }
      route.fulfill(new Route.FulfillOptions()
          .setResponse(response)
          .setBody(JsonPath.parse(body).set(path, value).jsonString()));
    } else {
      route.fallback();
    }
  }
}
