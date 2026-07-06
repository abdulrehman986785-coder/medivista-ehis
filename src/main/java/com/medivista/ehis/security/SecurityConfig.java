package com.medivista.ehis.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Spring Security configuration — form login, OAuth2 social providers, RBAC integration.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private final OAuthProviderRegistry oauthRegistry;

    public SecurityConfig(OAuthProviderRegistry oauthRegistry) {
        this.oauthRegistry = oauthRegistry;
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http.authorizeHttpRequests(auth -> auth
                        .requestMatchers("/", "/login", "/error", "/css/**", "/js/**", "/images/**", "/actuator/health").permitAll()
                        .requestMatchers("/admin/oauth/**").hasRole("ADMIN")
                        .requestMatchers("/api/v1/**").authenticated()
                        .anyRequest().authenticated())
                .formLogin(form -> form.loginPage("/login").defaultSuccessUrl("/dashboard", true))
                .logout(logout -> logout.logoutSuccessUrl("/"));

        if (oauthRegistry.anyEnabled()) {
            http.oauth2Login(oauth -> oauth.loginPage("/login").defaultSuccessUrl("/dashboard", true));
        }

        http.csrf(csrf -> csrf.ignoringRequestMatchers("/api/v1/**"));
        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

}
