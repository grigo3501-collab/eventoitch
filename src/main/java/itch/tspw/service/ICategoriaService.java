package itch.tspw.service;

import java.util.List;
import itch.tspw.model.Categoria;

// Interfaz: define QUÉ hace el servicio
public interface ICategoriaService {
    List<Categoria> buscarTodas();
    List<Categoria> buscarActivas(); // para el combo de eventos (las eliminadas no aparecen)
    Categoria buscarPorId(Integer id);
    List<Categoria> buscarPorNombre(String nombre);
    // Guarda. Si es nuevo y existía uno ELIMINADO (estatus 0) con el mismo nombre, lo reactiva
    // con los datos nuevos en vez de crear otro. Regresa true si se reactivó.
    boolean guardar(Categoria categoria);
    // Categoría activa con ese nombre exacto (para no repetirla), o null
    Categoria buscarPorNombreExacto(String nombre);
    void eliminar(Integer id);
}
