package com.storysignal.common.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI storySignalOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("StorySignal API")
                        .version("v1")
                        .description("Backend that discovers consumer-tech stories and generates "
                                + "Instagram/YouTube Shorts content packages."));
    }
}
