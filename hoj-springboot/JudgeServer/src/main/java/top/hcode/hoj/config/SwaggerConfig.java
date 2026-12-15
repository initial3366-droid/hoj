package top.hcode.hoj.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.context.annotation.Bean;
import org.springdoc.core.models.GroupedOpenApi;

@Configuration
@Profile({"dev", "test"})
public class SwaggerConfig {
    @Bean
    public GroupedOpenApi hojApi() {
        return GroupedOpenApi.builder().group("hoj").packagesToScan("top.hcode.hoj.controller").build();
    }
}
