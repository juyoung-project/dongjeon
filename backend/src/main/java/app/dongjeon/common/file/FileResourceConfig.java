package app.dongjeon.common.file;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Path;

@Configuration
public class FileResourceConfig implements WebMvcConfigurer {

    private final String location;

    public FileResourceConfig(@Value("${file.storage-dir}") String storageDir) {
        // 끝의 / 가 없으면 리소스 위치가 디렉터리로 해석되지 않는다.
        String uri = Path.of(storageDir).toAbsolutePath().normalize().toUri().toString();
        this.location = uri.endsWith("/") ? uri : uri + "/";
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/files/**").addResourceLocations(location);
    }
}
