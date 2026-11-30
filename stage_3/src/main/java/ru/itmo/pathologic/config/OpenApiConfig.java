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
                .title("Pathologic — REST API курсовой работы")
                .version("1.0")
                .description("""
                        1. Выполните POST /api/auth/login с логином и паролем.
                        2. Скопируйте accessToken из ответа.
                        3. Нажмите Authorize и вставьте токен без префикса Bearer.
                        4. Вызовите GET /api/me, чтобы увидеть профиль и роль.
                        
                        Через пять минут API вернёт 401. Чтобы войти заново или сменить роль,
                        нажмите Logout в окне Authorize, затем снова вызовите ручку входа.
                        """);

        SecurityScheme bearer = new SecurityScheme()
                .type(SecurityScheme.Type.HTTP)
                .scheme("bearer")
                .bearerFormat("JWT");
        return new OpenAPI()
                .info(info)
                .components(new Components().addSecuritySchemes("bearerAuth", bearer))
                .addSecurityItem(new SecurityRequirement().addList("bearerAuth"));
    }
}
