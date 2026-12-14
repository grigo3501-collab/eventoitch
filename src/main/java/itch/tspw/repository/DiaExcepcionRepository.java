package itch.tspw.repository;

import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import itch.tspw.model.DiaExcepcion;

public interface DiaExcepcionRepository extends JpaRepository<DiaExcepcion, Integer> {
    List<DiaExcepcion> findAllByOrderByFechaAsc();
    boolean existsByFecha(LocalDate fecha);
    // Busca un día ELIMINADO (estatus 0) con esa fecha, para reactivarlo (consulta nativa)
    @Query(value = "SELECT * FROM dias_excepcion WHERE fecha = ?1 AND estatus = 0 LIMIT 1", nativeQuery = true)
    DiaExcepcion buscarInactivo(LocalDate fecha);
}
