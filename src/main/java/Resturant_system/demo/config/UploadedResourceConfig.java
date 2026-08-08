package Resturant_system.demo.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Path;

@Configuration
public class UploadedResourceConfig implements WebMvcConfigurer {

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        String configured = System.getenv().getOrDefault("MENU_UPLOAD_DIRECTORY", "uploads/menu-images");
        Path menuDirectory = Path.of(configured).toAbsolutePath().normalize();
        registry.addResourceHandler("/uploads/menu-images/**")
                .addResourceLocations(menuDirectory.toUri().toString());
    }
}
