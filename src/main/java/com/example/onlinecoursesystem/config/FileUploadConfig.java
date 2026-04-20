package com.example.onlinecoursesystem.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Path;
import java.nio.file.Paths;

@Configuration
public class FileUploadConfig implements WebMvcConfigurer {
    
    @Value("${upload.dir:uploads}")
    private String uploadDirPath;
    
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // 获取项目根目录下的 uploads 文件夹的绝对路径
        Path uploadPath = Paths.get(System.getProperty("user.dir"), uploadDirPath).toAbsolutePath().normalize();
        String uploadAbsolutePath = uploadPath.toUri().toString();
        
        // 配置静态资源访问路径
        registry.addResourceHandler("/uploads/**")
                .addResourceLocations(uploadAbsolutePath + "/");
    }
}
