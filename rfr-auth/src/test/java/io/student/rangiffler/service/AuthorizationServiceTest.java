package io.student.rangiffler.service;

import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.endpoint.OAuth2ParameterNames;
import org.springframework.security.oauth2.server.authorization.OAuth2Authorization;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClient;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

class AuthorizationServiceTest {
  @Test
  void lookupWhileOtherLoginsStartAndFinish() throws Exception {
    var service = new SynchronizedAuthorizationService();
    var client = RegisteredClient.withId("client").clientId("client")
        .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
        .redirectUri("http://localhost/callback").build();
    var login = OAuth2Authorization.withRegisteredClient(client)
        .principalName("user").authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE);
    for (int i = 0; i < 32; i++) {
      service.save(login.id("login-" + i).attribute(OAuth2ParameterNames.STATE, "state-" + i).build());
    }
    var changing = login.id("changing").build();
    var start = new CyclicBarrier(2);
    try (var pool = Executors.newFixedThreadPool(2)) {
      var writer = pool.submit(() -> {
        start.await(5, TimeUnit.SECONDS);
        for (int i = 0; i < 2000; i++) {
          service.save(changing);
          service.remove(changing);
        }
        return null;
      });
      start.await(5, TimeUnit.SECONDS);
      for (int i = 0; i < 2000; i++) {
        assertNull(service.findByToken("absent", null));
      }
      writer.get(10, TimeUnit.SECONDS);
      assertNull(service.findById("changing"));
      assertNotNull(service.findByToken("state-31", null));
    }
  }
}
