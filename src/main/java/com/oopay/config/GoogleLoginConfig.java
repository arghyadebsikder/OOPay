package com.oopay.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import org.springframework.security.config.oauth2.client.CommonOAuth2Provider;
import org.springframework.security.oauth2.client.registration.*;

@Configuration
@ConditionalOnProperty(name = "oopay.google.enabled", havingValue = "true")
public class GoogleLoginConfig {
  @Bean
  ClientRegistrationRepository googleClients(
      @Value("${GOOGLE_CLIENT_ID}") String id, @Value("${GOOGLE_CLIENT_SECRET}") String secret) {
    return new InMemoryClientRegistrationRepository(CommonOAuth2Provider.GOOGLE.getBuilder("google")
        .clientId(id).clientSecret(secret).scope("openid", "profile", "email").build());
  }
}
