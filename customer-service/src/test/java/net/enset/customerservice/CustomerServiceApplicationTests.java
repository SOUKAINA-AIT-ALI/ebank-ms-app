package net.enset.customerservice;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.cloud.discovery.enabled=false",
        "eureka.client.enabled=false",
        "spring.security.oauth2.resourceserver.jwt.jwk-set-uri=http://localhost:8180/realms/ebank/protocol/openid-connect/certs"
})
@AutoConfigureMockMvc
class CustomerServiceApplicationTests {
    @Autowired
    private MockMvc mvc;

    @Test
    void contextLoads() {
    }

    @Test
    void customerApiRequiresOAuthOrInternalMcpToken() throws Exception {
        mvc.perform(get("/customers")).andExpect(status().isUnauthorized());
        mvc.perform(get("/customers").header("X-MCP-Token", "dev-credit-mcp-secret"))
                .andExpect(status().isOk());
        mvc.perform(get("/customers").header("X-MCP-Token", "wrong"))
                .andExpect(status().isUnauthorized());
    }

}
