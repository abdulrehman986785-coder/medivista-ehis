package com.medivista.ehis.config;

import org.springframework.boot.autoconfigure.security.servlet.PathRequest;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.configuration.WebSecurityCustomizer;

/**
 * Permits static resources without authentication; OAuth endpoints only when enabled.
 */
@Configuration
public class WebSecuritySupport {

    @Bean
    public WebSecurityCustomizer webSecurityCustomizer() {
        return web -> web.ignoring().requestMatchers(PathRequest.toStaticResources().atCommonLocations());
    }

    @Bean
    @ConditionalOnProperty(name = "ehis.oauth.google-enabled", havingValue = "false", matchIfMissing = true)
    public OAuthDisabledMarker oauthDisabledMarker() {
        return new OAuthDisabledMarker();
    }

    public static final class OAuthDisabledMarker {}

}
