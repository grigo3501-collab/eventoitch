package itch.tspw.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import itch.tspw.model.Evento;

public interface EventoRepository extends JpaRepository<Evento, Integer> {
    // Por título del evento
    List<Evento> findByTituloContainingIgnoreCase(String titulo);
    // Por lugar: el "_" entra a la relación espacio y busca en su nombre
    List<Evento> findByEspacio_NombreContainingIgnoreCase(String lugar);
    // ¿Hay eventos que usen esta categoría / este espacio? (para no borrar algo en uso)
    boolean existsByCategoria_IdCategoria(Integer idCategoria);
    boolean existsByEspacio_IdEspacio(Integer idEspacio);
    // ¿Ya hay un evento activo con ese título? (para no duplicarlo)
    Evento findFirstByTituloIgnoreCase(String titulo);
    // Busca un evento ELIMINADO (estatus 0) con ese título, para reactivarlo (consulta nativa)
    @Query(value = "SELECT * FROM eventos WHERE LOWER(titulo) = LOWER(?1) AND estatus = 0 LIMIT 1", nativeQuery = true)
    Evento buscarInactivoPorTitulo(String titulo);
}
