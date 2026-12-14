package itch.tspw.service;

import java.util.List;
import itch.tspw.model.Evento;

public interface IEventoService {
    List<Evento> buscarTodos();
    Evento buscarPorId(Integer id);
    List<Evento> buscarPorTitulo(String titulo);
    List<Evento> buscarPorLugar(String lugar);
    // Guarda. Si es nuevo y existía uno ELIMINADO (estatus 0) con el mismo título, lo reactiva
    // con los datos nuevos en vez de crear otro. Regresa true si se reactivó.
    boolean guardar(Evento evento);
    // Evento activo con ese título exacto (para no repetirlo), o null
    Evento buscarPorTituloExacto(String titulo);
    void eliminar(Integer id);
    boolean existePorCategoria(Integer idCategoria); // true si algún evento usa la categoría
    boolean existePorEspacio(Integer idEspacio);     // true si algún evento usa el espacio
}
