package io.student.rangiffler.auth.client;

import okhttp3.CookieJar;
import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.http.Field;
import retrofit2.http.FormUrlEncoded;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.Query;
import retrofit2.http.Tag;
import retrofit2.http.Url;

interface AuthApi {
  @GET("oauth2/authorize?response_type=code&scope=openid&code_challenge_method=S256")
  Call<ResponseBody> authorize(@Query("client_id") String clientId,
                               @Query("redirect_uri") String redirectUri,
                               @Query("code_challenge") String codeChallenge,
                               @Tag CookieJar cookies);

  @GET
  Call<ResponseBody> page(@Url String url, @Tag CookieJar cookies);

  @FormUrlEncoded
  @POST("login")
  Call<ResponseBody> login(@Field("_csrf") String csrf,
                           @Field("username") String username,
                           @Field("password") String password,
                           @Tag CookieJar cookies);

  @FormUrlEncoded
  @POST("oauth2/token")
  Call<ResponseBody> token(@Field("code") String code,
                           @Field("redirect_uri") String redirectUri,
                           @Field("code_verifier") String codeVerifier,
                           @Field("grant_type") String grantType,
                           @Field("client_id") String clientId);
}
