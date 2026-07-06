package com.medivista.ehis.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;

/**
 * Default in-memory users for development and Docker demo deployments.
 */
@Configuration
public class UserDetailsConfig {

    @Bean
    public UserDetailsService userDetailsService(org.springframework.security.crypto.password.PasswordEncoder encoder) {
        UserDetails admin = User.builder()
                .username("admin")
                .password(encoder.encode("admin"))
                .roles("ADMIN", "PHYSICIAN")
                .build();
        UserDetails clinician = User.builder()
                .username("clinician")
                .password(encoder.encode("clinician"))
                .roles("PHYSICIAN", "NURSE")
                .build();
        return new InMemoryUserDetailsManager(admin, clinician);
    }

}
