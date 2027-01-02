package io.student.rangiffler.config;

import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.ClientAuthenticationMethod;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2ErrorCodes;
import org.springframework.security.oauth2.core.endpoint.OAuth2ParameterNames;
import org.springframework.security.oauth2.server.authorization.authentication.OAuth2ClientAuthenticationToken;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClient;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClientRepository;

/**
 * Authenticates a public client by client_id for token revocation requests produced by
 * {@link PublicClientRevocationAuthenticationConverter}. Other client authentication requests
 * are left to the default Spring Authorization Server providers.
 */
public final class PublicClientRevocationAuthenticationProvider implements AuthenticationProvider {

  private final RegisteredClientRepository registeredClientRepository;

  public PublicClientRevocationAuthenticationProvider(RegisteredClientRepository registeredClientRepository) {
    this.registeredClientRepository = registeredClientRepository;
  }

  @Override
  public Authentication authenticate(Authentication authentication) {
    String clientId = authentication.getPrincipal().toString();
    RegisteredClient registeredClient = registeredClientRepository.findByClientId(clientId);
    if (registeredClient == null
        || !registeredClient.getClientAuthenticationMethods().contains(ClientAuthenticationMethod.NONE)) {
      throw new OAuth2AuthenticationException(new OAuth2Error(
          OAuth2ErrorCodes.INVALID_CLIENT, "Public client authentication failed: " + OAuth2ParameterNames.CLIENT_ID, null));
    }
    return new OAuth2ClientAuthenticationToken(registeredClient, ClientAuthenticationMethod.NONE, null);
  }

  @Override
  public boolean supports(Class<?> authentication) {
    return PublicClientRevocationAuthenticationConverter.RevocationClient.class.equals(authentication);
  }
}
