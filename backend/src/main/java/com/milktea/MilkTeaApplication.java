package com.milktea;

import com.milktea.config.UploadProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties(UploadProperties.class)
public class MilkTeaApplication {

    public static void main(String[] args) {
        SpringApplication.run(MilkTeaApplication.class, args);
    }
}
