package net.enset.creditservice;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.oauth2.jwt.Jwt;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:credit-test;DB_CLOSE_DELAY=-1",
        "spring.cloud.discovery.enabled=false",
        "eureka.client.enabled=false",
        "spring.kafka.listener.auto-startup=false",
        "spring.security.oauth2.resourceserver.jwt.jwk-set-uri=http://localhost:8180/realms/ebank/protocol/openid-connect/certs"
})
@AutoConfigureMockMvc
class CreditServiceApplicationTests {
    @Autowired
    private MockMvc mvc;
    @Autowired
    @Qualifier("keycloakAuthoritiesConverter")
    private Converter<Jwt, AbstractAuthenticationToken> roleConverter;

    @Test
    void contextLoads() { }

    @Test
    void advisorRoutesRejectAnonymousAndClientTokens() throws Exception {
        mvc.perform(get("/credit-requests/advisor/dashboard"))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/credit-requests/advisor/dashboard")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_CLIENT"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void advisorRoleCanReadDashboard() throws Exception {
        mvc.perform(get("/credit-requests/advisor/dashboard")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADVISOR"))))
                .andExpect(status().isOk());
    }

    @Test
    void keycloakRealmRolesBecomeSpringRoles() {
        Jwt token = Jwt.withTokenValue("test-token").header("alg", "none").subject("advisor-1")
                .claim("realm_access", java.util.Map.of("roles", java.util.List.of("ADVISOR"))).build();
        org.junit.jupiter.api.Assertions.assertTrue(roleConverter.convert(token).getAuthorities()
                .contains(new SimpleGrantedAuthority("ROLE_ADVISOR")));
    }
}
