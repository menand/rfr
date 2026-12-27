package io.student.rangiffler.service;

import org.jspecify.annotations.Nullable;
import org.springframework.security.oauth2.server.authorization.InMemoryOAuth2AuthorizationService;
import org.springframework.security.oauth2.server.authorization.OAuth2Authorization;
import org.springframework.security.oauth2.server.authorization.OAuth2AuthorizationService;
import org.springframework.security.oauth2.server.authorization.OAuth2TokenType;
import org.springframework.stereotype.Service;

@Service
public final class SynchronizedAuthorizationService implements OAuth2AuthorizationService {
  private final InMemoryOAuth2AuthorizationService delegate = new InMemoryOAuth2AuthorizationService();

  @Override
  public synchronized void save(OAuth2Authorization authorization) {
    delegate.save(authorization);
  }

  @Override
  public synchronized void remove(OAuth2Authorization authorization) {
    delegate.remove(authorization);
  }

  @Override
  public synchronized @Nullable OAuth2Authorization findById(String id) {
    return delegate.findById(id);
  }

  @Override
  public synchronized @Nullable OAuth2Authorization findByToken(String token, @Nullable OAuth2TokenType type) {
    return delegate.findByToken(token, type);
  }
}
