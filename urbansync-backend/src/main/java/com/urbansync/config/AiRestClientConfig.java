package com.urbansync.config;

import org.springframework.boot.web.client.RestClientCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.client.SimpleClientHttpRequestFactory;

@Configuration
public class AiRestClientConfig {

    @Bean
    @Order(Ordered.HIGHEST_PRECEDENCE)
    public RestClientCustomizer aiTimeoutCustomizer(AppProperties properties) {
        return builder -> {
            SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
            requestFactory.setConnectTimeout(properties.getAi().getConnectTimeoutMs());
            requestFactory.setReadTimeout(properties.getAi().getReadTimeoutMs());
            builder.requestFactory(requestFactory);
        };
    }
}
