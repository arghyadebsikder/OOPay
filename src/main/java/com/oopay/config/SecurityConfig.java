package com.oopay.config;

import com.oopay.audit.AuditService;
import com.oopay.service.UserService;
import java.util.*;
import org.springframework.context.annotation.*;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.*;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.*;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.WebAuthenticationDetails;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;

@Configuration
public class SecurityConfig {
  @Bean
  static PasswordEncoder passwordEncoder() {
    return new BCryptPasswordEncoder();
  }

  @Bean
  AuthenticationProvider authenticationProvider(UserService users) {
    return new AuthenticationProvider() {
      public Authentication authenticate(Authentication auth) {
        var d = auth.getDetails() instanceof WebAuthenticationDetails x ? x : null;
        var u =
            users.authenticate(
                auth.getName(),
                String.valueOf(auth.getCredentials()),
                d == null ? "" : d.getRemoteAddress(),
                "Browser session");
        return new UsernamePasswordAuthenticationToken(
            u.getMobile(), null, List.of(new SimpleGrantedAuthority("ROLE_" + u.getRole())));
      }

      public boolean supports(Class<?> type) {
        return UsernamePasswordAuthenticationToken.class.isAssignableFrom(type);
      }
    };
  }

  @Bean
  SecurityFilterChain security(
      HttpSecurity http, AuthenticationProvider provider, AuditService audit, UserService users,
      ObjectProvider<ClientRegistrationRepository> google) throws Exception {
    http.authenticationProvider(provider)
        .authorizeHttpRequests(
            a ->
                a.requestMatchers(
                        "/",
                        "/login",
                        "/oauth2/**", "/login/oauth2/**",
                        "/register",
                        "/register/**",
                        "/verify/**",
                        "/css/**",
                        "/js/**",
                        "/img/**",
                        "/fonts/**",
                        "/vendor/**",
                        "/error")
                    .permitAll()
                    .requestMatchers(HttpMethod.GET, "/admin/**", "/api/v1/admin/**")
                    .hasRole("ADMIN")
                    .requestMatchers("/admin/**", "/api/v1/admin/**")
                    .hasRole("ADMIN")
                    .requestMatchers("/app/**", "/api/v1/**")
                    .hasAnyRole("CUSTOMER", "MERCHANT")
                    .anyRequest()
                    .authenticated())
        .formLogin(
            f ->
                f.loginPage("/login")
                    .usernameParameter("mobile")
                    .passwordParameter("password")
                    .successHandler(
                        (req, res, auth) ->
                            res.sendRedirect(
                                auth.getAuthorities().stream()
                                        .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"))
                                    ? "/admin/dashboard"
                                    : "/app/dashboard"))
                    .failureUrl("/login?error"))
        .logout(
            l ->
                l.logoutSuccessUrl("/login?logout")
                    .deleteCookies("JSESSIONID")
                    .addLogoutHandler(
                        (req, res, auth) ->
                            audit.log("AUTH", "LOGOUT", "Session", null, "SUCCESS", Map.of())))
        .sessionManagement(
            s -> s.invalidSessionUrl("/login?expired").sessionFixation(f -> f.migrateSession()))
        .exceptionHandling(
            e ->
                e.accessDeniedHandler(
                    (req, res, ex) -> {
                      audit.failure(
                          "SECURITY",
                          "ACCESS_DENIED",
                          "Route",
                          req.getRequestURI(),
                          "Permission denied");
                      res.sendError(403);
                    }));
    if (google.getIfAvailable() != null) {
      http.oauth2Login(o -> o.loginPage("/login").successHandler((req, res, auth) -> {
        try {
          OidcUser identity = (OidcUser) auth.getPrincipal();
          if (!Boolean.TRUE.equals(identity.getEmailVerified())) throw new BadCredentialsException("Unverified Google email");
          var session = req.getSession();
          var link = session.getAttribute("googleLinkUser");
          var at = session.getAttribute("googleLinkAt");
          session.removeAttribute("googleLinkUser");
          session.removeAttribute("googleLinkAt");
          var u = link instanceof UUID id && at instanceof java.time.Instant time
                  && time.isAfter(java.time.Instant.now().minusSeconds(300))
              ? users.linkGoogle(id, identity.getSubject()) : users.googleLogin(identity.getSubject());
          var context = SecurityContextHolder.createEmptyContext();
          context.setAuthentication(new UsernamePasswordAuthenticationToken(u.getMobile(), null,
              List.of(new SimpleGrantedAuthority("ROLE_" + u.getRole()))));
          SecurityContextHolder.setContext(context);
          session.setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY, context);
          res.sendRedirect("/app/dashboard");
        } catch (org.springframework.security.core.AuthenticationException ex) {
          SecurityContextHolder.clearContext();
          req.getSession().removeAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY);
          res.sendRedirect("/login?googleError");
        }
      }).failureHandler((req, res, ex) -> {
        req.getSession().removeAttribute("googleLinkUser");
        req.getSession().removeAttribute("googleLinkAt");
        res.sendRedirect("/login?googleError");
      }));
    }
    http.headers(
        h ->
            h.contentSecurityPolicy(
                c ->
                    c.policyDirectives(
                        "default-src 'self'; script-src 'self'; style-src 'self' 'unsafe-inline';"
                            + " font-src 'self'; img-src 'self' data: blob:; connect-src 'self';"
                            + " media-src 'self' blob:; object-src 'none'; base-uri 'self';"
                            + " frame-ancestors 'none'; form-action 'self'")));
    return http.build();
  }
}
