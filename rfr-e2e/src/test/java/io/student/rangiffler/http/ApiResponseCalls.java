package io.student.rangiffler.http;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.lang.annotation.Annotation;
import java.lang.reflect.Type;
import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.CallAdapter;
import retrofit2.Response;
import retrofit2.Retrofit;

final class ApiResponseCalls extends CallAdapter.Factory {
  @Override
  public CallAdapter<?, ?> get(Type returnType, Annotation[] annotations, Retrofit retrofit) {
    if (getRawType(returnType) != ApiResponse.class) {
      return null;
    }
    return new CallAdapter<ResponseBody, ApiResponse>() {
      @Override
      public Type responseType() {
        return ResponseBody.class;
      }

      @Override
      public ApiResponse adapt(Call<ResponseBody> call) {
        try {
          Response<ResponseBody> response = call.execute();
          try (ResponseBody body = response.isSuccessful() ? response.body() : response.errorBody()) {
            return new ApiResponse(response.raw(), body == null ? "" : body.string());
          }
        } catch (IOException e) {
          throw new UncheckedIOException(call.request().method() + " " + call.request().url().encodedPath() + " failed", e);
        }
      }
    };
  }
}
