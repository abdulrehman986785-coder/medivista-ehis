package com.medivista.ehis.presentation.admin;

import com.medivista.ehis.security.OAuthProviderRegistry;
import com.medivista.ehis.security.OAuthProviderRegistry.OAuthCredentials;
import com.medivista.ehis.security.OAuthProviderRegistry.Provider;
import com.medivista.ehis.security.RbacService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.stream.Collectors;

/**
 * Admin panel for configuring third-party OAuth API keys and tokens.
 */
@Controller
@RequestMapping("/admin/oauth")
public class OAuthAdminController {

    private final OAuthProviderRegistry registry;
    private final RbacService rbac;

    public OAuthAdminController(OAuthProviderRegistry registry, RbacService rbac) {
        this.registry = registry;
        this.rbac = rbac;
    }

    @GetMapping
    public String settings(Model model, Authentication auth) {
        model.addAttribute("providers", Provider.values());
        model.addAttribute("enabled", registry);
        model.addAttribute("credentials", registry.snapshot());
        model.addAttribute("canEdit", rbac.canConfigureOAuth(auth.getAuthorities().stream()
                .map(a -> a.getAuthority()).collect(Collectors.toSet())));
        return "admin/oauth-settings";
    }

    @PostMapping("/save")
    public String save(@RequestParam Provider provider,
                       @RequestParam String clientId,
                       @RequestParam String clientSecret,
                       @RequestParam(required = false) String apiToken,
                       @RequestParam(defaultValue = "true") boolean active,
                       Authentication auth) {
        var roles = auth.getAuthorities().stream().map(a -> a.getAuthority()).collect(Collectors.toSet());
        if (!rbac.canConfigureOAuth(roles)) {
            return "redirect:/admin/oauth?error=forbidden";
        }
        registry.updateCredentials(provider, new OAuthCredentials(clientId, clientSecret, apiToken, active));
        return "redirect:/admin/oauth?saved=" + provider.name();
    }

}
