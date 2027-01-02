package io.student.rangiffler.api;

import okhttp3.RequestBody;
import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.Header;
import retrofit2.http.POST;

interface GraphQlApi {
  @POST("graphql")
  Call<ResponseBody> execute(@Header("Authorization") String authorization, @Body RequestBody body);
}
