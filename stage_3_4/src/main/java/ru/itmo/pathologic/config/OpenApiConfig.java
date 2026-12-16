package ru.itmo.pathologic.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {
    @Bean
    OpenAPI openAPI() {
        Info info = new Info()
                .title("Pathologic")
                .version("1.0");

        SecurityScheme session = new SecurityScheme()
                .type(SecurityScheme.Type.APIKEY).in(SecurityScheme.In.COOKIE).name("PATHOLOGIC_SESSION");
        SecurityScheme remembered = new SecurityScheme()
                .type(SecurityScheme.Type.APIKEY).in(SecurityScheme.In.COOKIE).name("PATHOLOGIC_REMEMBER");

        return new OpenAPI()
                .info(info)
                .components(new Components().addSecuritySchemes("session", session).addSecuritySchemes("remember", remembered))
                .addSecurityItem(new SecurityRequirement().addList("session"))
                .addSecurityItem(new SecurityRequirement().addList("remember"));
    }
}
