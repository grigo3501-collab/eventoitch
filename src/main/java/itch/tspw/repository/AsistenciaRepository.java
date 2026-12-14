package itch.tspw.repository;

import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import itch.tspw.model.Asistencia;

public interface AsistenciaRepository extends JpaRepository<Asistencia, Integer> {

    List<Asistencia> findAllByOrderByFechaHoraEntradaDesc();

    // Por evento
    List<Asistencia> findByEvento_IdEventoOrderByFechaHoraEntradaDesc(Integer idEvento);

    // Por día: entre las 00:00 y las 23:59 de esa fecha
    List<Asistencia> findByFechaHoraEntradaBetweenOrderByFechaHoraEntradaDesc(LocalDateTime desde, LocalDateTime hasta);

    // Por evento y día
    List<Asistencia> findByEvento_IdEventoAndFechaHoraEntradaBetweenOrderByFechaHoraEntradaDesc(
            Integer idEvento, LocalDateTime desde, LocalDateTime hasta);

    // Las asistencias de un usuario (para "Mi asistencia")
    List<Asistencia> findByUsuario_IdUsuarioOrderByFechaHoraEntradaDesc(Integer idUsuario);

    // Busca por nombre o apellidos del participante (para el docente)
    List<Asistencia> findByUsuario_NombreContainingIgnoreCaseOrUsuario_ApellidosContainingIgnoreCaseOrderByFechaHoraEntradaDesc(
            String nombre, String apellidos);

    // Las asistencias de una inscripción (para el detalle)
    List<Asistencia> findByInscripcion_IdInscripcionOrderByFechaHoraEntradaAsc(Integer idInscripcion);

    // ¿Ya se registró la asistencia de esta inscripción ese día? (no se permite doble registro)
    boolean existsByInscripcion_IdInscripcionAndFechaHoraEntradaBetween(
            Integer idInscripcion, LocalDateTime desde, LocalDateTime hasta);

    // ¿Hay asistencias con este evento / esta inscripción? (para no borrar algo en uso)
    boolean existsByEvento_IdEvento(Integer idEvento);
    boolean existsByInscripcion_IdInscripcion(Integer idInscripcion);

    // Busca una asistencia ELIMINADA (estatus 0) de esa inscripción en ese día, para reactivarla (consulta nativa)
    @Query(value = "SELECT * FROM asistencias WHERE id_inscripcion = ?1 AND fecha_hora_entrada BETWEEN ?2 AND ?3 AND estatus = 0 LIMIT 1", nativeQuery = true)
    Asistencia buscarInactivaDelDia(Integer idInscripcion, LocalDateTime desde, LocalDateTime hasta);
}
