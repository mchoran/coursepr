package ru.coursepr.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI courseprOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("CoursePR — бронирование переговорных")
                        .description("REST API сервиса бронирования переговорных комнат")
                        .version("1.0.0")
                        .contact(new Contact().name("coursepr")));
    }
}
