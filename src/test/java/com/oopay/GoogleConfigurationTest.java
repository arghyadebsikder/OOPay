package com.oopay;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest(properties={"oopay.google.enabled=true", "GOOGLE_CLIENT_ID=configuration-test-client", "GOOGLE_CLIENT_SECRET=configuration-test-secret"})
@ActiveProfiles("test")
class GoogleConfigurationTest {
  @Autowired org.springframework.web.context.WebApplicationContext context;

  @Test void configuredGoogleLoginStartsAStateProtectedAuthorizationRequest() throws Exception {
    var mvc = org.springframework.test.web.servlet.setup.MockMvcBuilders.webAppContextSetup(context)
        .apply(org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity()).build();
    mvc.perform(get("/oauth2/authorization/google"))
        .andExpect(status().is3xxRedirection())
        .andExpect(header().string("Location", org.hamcrest.Matchers.allOf(
            org.hamcrest.Matchers.startsWith("https://accounts.google.com/"),
            org.hamcrest.Matchers.containsString("state="), org.hamcrest.Matchers.containsString("nonce="),
            org.hamcrest.Matchers.containsString("client_id=configuration-test-client"))));
  }
}
