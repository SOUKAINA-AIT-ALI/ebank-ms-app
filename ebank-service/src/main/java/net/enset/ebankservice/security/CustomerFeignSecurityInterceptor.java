package net.enset.ebankservice.security;

import feign.RequestInterceptor;
import feign.RequestTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

@Component
public class CustomerFeignSecurityInterceptor implements RequestInterceptor {
    private final String mcpSharedSecret;

    public CustomerFeignSecurityInterceptor(@Value("${app.mcp.shared-secret}") String mcpSharedSecret) {
        this.mcpSharedSecret = mcpSharedSecret;
    }

    @Override
    public void apply(RequestTemplate template) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication instanceof JwtAuthenticationToken jwt) {
            template.header("Authorization", "Bearer " + jwt.getToken().getTokenValue());
        } else if (authentication != null && authentication.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_SERVICE"))) {
            template.header("X-MCP-Token", mcpSharedSecret);
        }
    }
}
