package com.projex.multi_model_spring_ai.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class SwaggerConfig {
    @Bean
    public OpenAPI openAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Spring AI Demo API")
                        .description("REST API documentation for Spring AI Demo")
                        .version("v1.0.0")
                        .contact(new Contact()
                                .name("Lakshminarayan")
                                .email("dev@example.com")))
                .servers(List.of(
                        new Server().url("http://localhost:8080").description("Local Dev")
                ));
    }

//    private Info apiInfo() {
//        return new Info()
//                .title("Spring AI Demo API")
//                .description("REST API documentation for Spring AI Demo application")
//                .version("v1.0.0")
//                .contact(new Contact()
//                        .name("Lakshminarayan")
//                        .email("dev@example.com")
//                        .url("https://github.com/yourusername"))
//                .license(new License()
//                        .name("Apache 2.0")
//                        .url("https://www.apache.org/licenses/LICENSE-2.0"));
//    }
}
