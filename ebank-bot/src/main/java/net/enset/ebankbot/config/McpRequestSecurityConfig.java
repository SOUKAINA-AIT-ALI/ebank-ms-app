package net.enset.ebankbot.config;

import io.modelcontextprotocol.client.transport.customizer.McpSyncHttpClientRequestCustomizer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class McpRequestSecurityConfig {
    @Bean
    McpSyncHttpClientRequestCustomizer mcpSharedTokenCustomizer(
            @Value("${credit.mcp.shared-secret}") String sharedSecret) {
        return (builder, method, endpoint, body, context) ->
                builder.header("X-MCP-Token", sharedSecret);
    }
}
