package com.lzq.travel.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Path;
import java.nio.file.Paths;

@Configuration
public class StaticResourceConfig implements WebMvcConfigurer {
    @Value("${app.upload.dir}") private String uploadDir;

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // uploadDir 可能是相对路径（./uploads）：
        // 先转绝对路径并标准化（去掉 . / ..），再用 toUri() 生成标准 file:/// 形式，
        // 不能手工拼 "file:" + Windows 路径 —— 反斜杠与 "\.\" 会让 Spring 解析失败，
        // 表现为图片 404：No static resource xxx.jpg
        Path dir = Paths.get(uploadDir).toAbsolutePath().normalize();
        String location = dir.toUri().toString();
        registry.addResourceHandler("/uploads/**").addResourceLocations(location);
    }
}
