package io.student.rangiffler.stand;

import java.io.IOException;
import java.net.InetAddress;
import java.net.URI;
import java.net.UnknownHostException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.function.IntPredicate;

public final class HttpService implements Service {
  private static final Duration TIMEOUT = Duration.ofSeconds(5);
  private static final HttpClient CLIENT = HttpClient.newBuilder()
      .version(HttpClient.Version.HTTP_1_1)
      .connectTimeout(TIMEOUT)
      .build();

  private final String name;
  private final String hint;
  private final HttpRequest request;
  private final IntPredicate accepted;

  public HttpService(String name, String hint, URI uri) {
    this(name, hint, HttpRequest.newBuilder(uri).GET().build(), status -> status >= 200 && status < 300);
  }

  public HttpService(String name, String hint, HttpRequest request, IntPredicate accepted) {
    this.name = name;
    this.hint = hint;
    this.request = HttpRequest.newBuilder(request, (key, value) -> true).timeout(TIMEOUT).build();
    this.accepted = accepted;
  }

  @Override
  public String name() {
    return name;
  }

  @Override
  public String hint() {
    return hint;
  }

  @Override
  public boolean responds() {
    URI uri = request.uri();
    if (!"localhost".equalsIgnoreCase(uri.getHost())) {
      return send(request);
    }
    try {
      for (InetAddress address : InetAddress.getAllByName(uri.getHost())) {
        String host = address.getHostAddress();
        if (host.contains(":")) {
          host = "[" + host + "]";
        }
        URI target = URI.create(uri.toString().replaceFirst("(?i)://localhost", "://" + host));
        if (send(HttpRequest.newBuilder(request, (key, value) -> true).uri(target).build())) {
          return true;
        }
      }
      return false;
    } catch (UnknownHostException failure) {
      return false;
    }
  }

  private boolean send(HttpRequest probe) {
    try {
      return accepted.test(CLIENT.send(probe, HttpResponse.BodyHandlers.discarding()).statusCode());
    } catch (IOException failure) {
      return false;
    } catch (InterruptedException interrupted) {
      Thread.currentThread().interrupt();
      throw new IllegalStateException("Interrupted while checking " + name, interrupted);
    }
  }
}
