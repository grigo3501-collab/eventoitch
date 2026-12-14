package itch.tspw.service;

import java.util.List;
import itch.tspw.model.Espacio;

public interface IEspacioService {
    List<Espacio> buscarTodos();
    List<Espacio> buscarActivos(); // para los combos (los eliminados no aparecen)
    Espacio buscarPorId(Integer id);
    List<Espacio> buscarPorNombre(String nombre);
    // Guarda. Si es nuevo y existía uno ELIMINADO (estatus 0) con el mismo nombre, lo reactiva
    // con los datos nuevos en vez de crear otro. Regresa true si se reactivó.
    boolean guardar(Espacio espacio);
    // Espacio activo con ese nombre exacto (para no repetirlo), o null
    Espacio buscarPorNombreExacto(String nombre);
    void eliminar(Integer id);
}
