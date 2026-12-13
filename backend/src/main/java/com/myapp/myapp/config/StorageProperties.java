package com.myapp.myapp.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Getter
@Setter
@ConfigurationProperties(prefix = "app.storage")
public class StorageProperties {
    private String uploadDir = "./uploads";
    private long maxImageBytes = 5L * 1024 * 1024;
}

