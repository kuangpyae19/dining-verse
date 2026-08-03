package Resturant_system.demo.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Path;

@Configuration
public class UploadedResourceConfig implements WebMvcConfigurer {

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        String configuredDirectory = System.getenv().getOrDefault(
                "MENU_UPLOAD_DIRECTORY",
                Path.of("uploads", "menu-images").toString()
        );

        Path menuImageDirectory = Path.of(configuredDirectory)
                .toAbsolutePath()
                .normalize();

        String resourceLocation = menuImageDirectory.toUri().toString();
        if (!resourceLocation.endsWith("/")) {
            resourceLocation += "/";
        }

        registry.addResourceHandler("/uploads/menu-images/**")
                .addResourceLocations(resourceLocation);
    }
}
