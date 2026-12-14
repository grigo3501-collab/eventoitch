package itch.tspw.util;

import java.io.File;
import java.util.UUID;
import org.springframework.web.multipart.MultipartFile;

public class Utileria {

    // Guarda el archivo con un nombre único y regresa ese nombre (o null si falla)
    public static String guardarArchivo(MultipartFile archivo, String ruta) {
        String nombre = UUID.randomUUID().toString().substring(0, 8) + "_"
                + archivo.getOriginalFilename().replace(" ", "-");
        try {
            File carpeta = new File(ruta);
            if (!carpeta.exists()) carpeta.mkdirs(); // crea la carpeta si no existe
            archivo.transferTo(new File(ruta + nombre));
            return nombre;
        } catch (Exception e) {
            System.out.println("Error al guardar archivo: " + e.getMessage());
            return null;
        }
    }

    // Borra la foto anterior (no borra la imagen por defecto)
    public static void eliminarArchivo(String nombre, String ruta) {
        if (nombre != null && !nombre.equals("no-image.png")) {
            new File(ruta + nombre).delete();
        }
    }
}
