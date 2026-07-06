package com.medivista.ehis.security;

import com.medivista.ehis.config.EhisProperties;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Runtime registry for social OAuth provider credentials configured via admin panel.
 */
@Component
public class OAuthProviderRegistry {

    public enum Provider { GOOGLE, LINKEDIN, TWITTER, INSTAGRAM }

    private final EhisProperties properties;
    private final Map<Provider, OAuthCredentials> credentials = new ConcurrentHashMap<>();

    public OAuthProviderRegistry(EhisProperties properties) {
        this.properties = properties;
    }

    public boolean anyEnabled() {
        return properties.getOauth().isGoogleEnabled()
                || properties.getOauth().isLinkedinEnabled()
                || properties.getOauth().isTwitterEnabled()
                || properties.getOauth().isInstagramEnabled();
    }

    public boolean isEnabled(Provider provider) {
        return switch (provider) {
            case GOOGLE -> properties.getOauth().isGoogleEnabled();
            case LINKEDIN -> properties.getOauth().isLinkedinEnabled();
            case TWITTER -> properties.getOauth().isTwitterEnabled();
            case INSTAGRAM -> properties.getOauth().isInstagramEnabled();
        };
    }

    public void updateCredentials(Provider provider, OAuthCredentials creds) {
        credentials.put(provider, creds);
    }

    public OAuthCredentials getCredentials(Provider provider) {
        return credentials.get(provider);
    }

    public Map<Provider, OAuthCredentials> snapshot() {
        return new EnumMap<>(credentials);
    }

    public record OAuthCredentials(String clientId, String clientSecret, String apiToken, boolean active) {}

}
