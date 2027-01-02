package io.student.rangiffler.auth;

import io.student.rangiffler.http.ApiResponse;
import okhttp3.CookieJar;
import retrofit2.http.Field;
import retrofit2.http.FormUrlEncoded;
import retrofit2.http.GET;
import retrofit2.http.Header;
import retrofit2.http.Headers;
import retrofit2.http.POST;
import retrofit2.http.Query;
import retrofit2.http.Tag;
import retrofit2.http.Url;

public interface AuthApi {
  @GET(".well-known/openid-configuration")
  ApiResponse openidConfiguration();

  @GET(".well-known/oauth-authorization-server")
  ApiResponse authorizationServerMetadata();

  @GET("oauth2/jwks")
  ApiResponse jwks();

  @GET("oauth2/authorize")
  ApiResponse authorize(@Query("response_type") String responseType,
                        @Query("client_id") String clientId,
                        @Query("scope") String scope,
                        @Query("redirect_uri") String redirectUri,
                        @Query("code_challenge") String codeChallenge,
                        @Query("code_challenge_method") String codeChallengeMethod,
                        @Query("state") String state,
                        @Tag CookieJar cookies);

  @FormUrlEncoded
  @POST("oauth2/authorize")
  ApiResponse consent(@Field("client_id") String clientId,
                      @Field("state") String state,
                      @Field("scope") String scope,
                      @Tag CookieJar cookies);

  @GET
  ApiResponse page(@Url String url, @Tag CookieJar cookies);

  @GET("login")
  ApiResponse loginPage(@Tag CookieJar cookies);

  @FormUrlEncoded
  @Headers("Accept-Language: en")
  @POST("login")
  ApiResponse login(@Field("_csrf") String csrf,
                    @Field("username") String username,
                    @Field("password") String password,
                    @Tag CookieJar cookies);

  @FormUrlEncoded
  @Headers("Accept: application/json")
  @POST("oauth2/token")
  ApiResponse token(@Field("code") String code,
                    @Field("redirect_uri") String redirectUri,
                    @Field("code_verifier") String codeVerifier,
                    @Field("grant_type") String grantType,
                    @Field("client_id") String clientId);

  @Headers("Accept: application/json")
  @GET("userinfo")
  ApiResponse userinfo(@Header("Authorization") String authorization);

  @FormUrlEncoded
  @Headers("Accept: application/json")
  @POST("oauth2/revoke")
  ApiResponse revoke(@Field("token") String token,
                     @Field("token_type_hint") String tokenTypeHint,
                     @Field("client_id") String clientId);

  @GET("connect/logout")
  ApiResponse logout(@Query("id_token_hint") String idTokenHint,
                     @Query("post_logout_redirect_uri") String postLogoutRedirectUri,
                     @Query("state") String state,
                     @Tag CookieJar cookies);

  @GET("register")
  ApiResponse registerPage(@Tag CookieJar cookies);

  @FormUrlEncoded
  @POST("register")
  ApiResponse register(@Field("_csrf") String csrf,
                       @Field("username") String username,
                       @Field("password") String password,
                       @Field("passwordSubmit") String passwordSubmit,
                       @Tag CookieJar cookies);
}
