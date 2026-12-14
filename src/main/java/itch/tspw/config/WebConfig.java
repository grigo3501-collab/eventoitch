package itch.tspw.config;

import java.io.File;
import java.io.InputStream;
import java.nio.file.Files;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import jakarta.annotation.PostConstruct;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Value("${eventoitch.ruta.imagenes}")
    private String rutaImagenes;

    // Se ejecuta una vez al arrancar la app
    @PostConstruct
    public void crearCarpetaImagenes() {
        File carpeta = new File(rutaImagenes);
        if (!carpeta.exists()) carpeta.mkdirs(); // crea c:/eventoitch/img-espacios/

        // Copia no-image.png desde static/imagenes si todavía no está en la carpeta
        File porDefecto = new File(rutaImagenes + "no-image.png");
        if (!porDefecto.exists()) {
            try (InputStream in = new ClassPathResource("static/imagenes/no-image.png").getInputStream()) {
                Files.copy(in, porDefecto.toPath());
            } catch (Exception e) {
                System.out.println("No se encontró static/imagenes/no-image.png: " + e.getMessage());
            }
        }
    }

    // localhost:8080/imagenes/foto.jpg -> c:/eventoitch/img-espacios/foto.jpg
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/imagenes/**")
                .addResourceLocations("file:" + rutaImagenes);
    }
}
