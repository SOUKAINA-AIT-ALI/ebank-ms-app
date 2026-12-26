package net.enset.ebankbot;

import org.junit.jupiter.api.Test;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;

@SpringBootTest(properties = {
        "spring.ai.mcp.client.enabled=false",
        "spring.ai.openai.api-key=test-key",
        "spring.security.oauth2.resourceserver.jwt.jwk-set-uri=http://localhost:8180/realms/ebank/protocol/openid-connect/certs",
        "spring.cloud.discovery.enabled=false",
        "eureka.client.enabled=false"
})
@Import(EbankBotApplicationTests.TestToolsConfiguration.class)
class EbankBotApplicationTests {

    @TestConfiguration
    static class TestToolsConfiguration {
        @Bean
        ToolCallbackProvider testToolCallbackProvider() {
            return ToolCallbackProvider.from();
        }
    }

    @Test
    void contextLoads() {
    }

}
