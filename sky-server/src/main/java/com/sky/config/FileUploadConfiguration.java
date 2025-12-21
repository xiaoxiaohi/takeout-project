package com.sky.config;

import com.sky.utils.FileUploadUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@Slf4j
public class FileUploadConfiguration {
    @Bean
    @ConditionalOnMissingBean
    public FileUploadUtil fileUploadUtil() {
        log.info("开始创建文件上传工具类对象...");
        return new FileUploadUtil();
    }
}
