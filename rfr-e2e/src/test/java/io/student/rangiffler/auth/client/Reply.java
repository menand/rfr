package io.student.rangiffler.auth.client;

import java.io.IOException;
import java.io.UncheckedIOException;
import okhttp3.HttpUrl;
import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Response;

final class Reply {
  private final Call<ResponseBody> call;

  Reply(Call<ResponseBody> call) {
    this.call = call;
  }

  HttpUrl redirect() {
    Response<ResponseBody> response = response();
    String location = response.headers().get("Location");
    if (response.code() != 302 || location == null) {
      throw new IllegalStateException(description(response) + " is not a redirect");
    }
    return response.raw().request().url().resolve(location);
  }

  String body() {
    Response<ResponseBody> response = response();
    if (!response.isSuccessful() || response.body() == null) {
      throw new IllegalStateException(description(response) + " is not successful: " + error(response));
    }
    try (ResponseBody body = response.body()) {
      return body.string();
    } catch (IOException e) {
      throw new UncheckedIOException("Body of " + description(response) + " is unreadable", e);
    }
  }

  private Response<ResponseBody> response() {
    try {
      return call.execute();
    } catch (IOException e) {
      throw new UncheckedIOException(call.request().method() + " " + call.request().url() + " failed", e);
    }
  }

  private static String error(Response<ResponseBody> response) {
    try (ResponseBody body = response.errorBody()) {
      return body == null ? "no body" : body.string();
    } catch (IOException e) {
      return "unreadable body " + e;
    }
  }

  private static String description(Response<ResponseBody> response) {
    return "Response " + response.code() + " to " + response.raw().request().method() + " "
        + response.raw().request().url();
  }
}
