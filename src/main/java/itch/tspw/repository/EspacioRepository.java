package itch.tspw.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import itch.tspw.model.Espacio;

public interface EspacioRepository extends JpaRepository<Espacio, Integer> {
    // WHERE nombre LIKE %texto% (sin importar mayúsculas)
    List<Espacio> findByNombreContainingIgnoreCase(String nombre);
    List<Espacio> findAllByOrderByNombreAsc();
    // ¿Ya hay un espacio activo con ese nombre? (para no duplicarlo)
    Espacio findFirstByNombreIgnoreCase(String nombre);
    // Busca un espacio ELIMINADO (estatus 0) con ese nombre, para reactivarlo (consulta nativa)
    @Query(value = "SELECT * FROM espacios WHERE LOWER(nombre) = LOWER(?1) AND estatus = 0 LIMIT 1", nativeQuery = true)
    Espacio buscarInactivoPorNombre(String nombre);
}
