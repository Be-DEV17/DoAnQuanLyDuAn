package com.yogastudio;

import com.yogastudio.config.AppProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
@EnableConfigurationProperties(AppProperties.class)
public class YogaStudioApplication {

    public static void main(String[] args) {
        SpringApplication.run(YogaStudioApplication.class, args);
    }
}
