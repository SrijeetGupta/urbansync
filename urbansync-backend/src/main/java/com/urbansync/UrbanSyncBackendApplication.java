package com.urbansync;

import com.urbansync.config.AppProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties(AppProperties.class)
public class UrbanSyncBackendApplication {

    public static void main(String[] args) {
        SpringApplication.run(UrbanSyncBackendApplication.class, args);
    }
}
