package io.student.rangiffler.auth;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;

public final class Pkce {
  private final String verifier;

  public Pkce() {
    this(verifier(new SecureRandom()));
  }

  private Pkce(String verifier) {
    this.verifier = verifier;
  }

  public String verifier() {
    return verifier;
  }

  public String challenge() {
    try {
      return Base64.getUrlEncoder().withoutPadding().encodeToString(
          MessageDigest.getInstance("SHA-256").digest(verifier.getBytes(StandardCharsets.US_ASCII))
      );
    } catch (NoSuchAlgorithmException e) {
      throw new IllegalStateException("SHA-256 is unavailable for the PKCE code challenge", e);
    }
  }

  private static String verifier(SecureRandom random) {
    byte[] bytes = new byte[32];
    random.nextBytes(bytes);
    return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
  }
}
