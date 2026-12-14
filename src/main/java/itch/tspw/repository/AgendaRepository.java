package itch.tspw.repository;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import itch.tspw.model.Agenda;
import itch.tspw.model.EstadoDisponibilidad;

// Todas las consultas se ordenan por fecha de inicio y luego por hora de inicio
public interface AgendaRepository extends JpaRepository<Agenda, Integer> {

    // Todas, ordenadas
    List<Agenda> findAllByOrderByFechaInicioAscHoraInicioAsc();

    /*
     * Agendas que ocupan algún día entre "desde" y "hasta":
     * fechaInicio <= hasta  Y  fechaFin >= desde.
     * Para una fecha específica se manda la misma fecha dos veces.
     */
    List<Agenda> findByFechaInicioLessThanEqualAndFechaFinGreaterThanEqualOrderByFechaInicioAscHoraInicioAsc(
            LocalDate hasta, LocalDate desde);

    // Hora específica: lo que está ocurriendo a esa hora (horaInicio <= hora <= horaFin)
    List<Agenda> findByHoraInicioLessThanEqualAndHoraFinGreaterThanEqualOrderByFechaInicioAscHoraInicioAsc(
            LocalTime hora1, LocalTime hora2);

    // Rango de horas: lo que empieza entre las dos horas
    List<Agenda> findByHoraInicioBetweenOrderByFechaInicioAscHoraInicioAsc(LocalTime desde, LocalTime hasta);

    // Por título del evento (el "_" entra a la relación evento)
    List<Agenda> findByEvento_TituloContainingIgnoreCaseOrderByFechaInicioAscHoraInicioAsc(String titulo);

    // Por nombre del espacio
    List<Agenda> findByEspacio_NombreContainingIgnoreCaseOrderByFechaInicioAscHoraInicioAsc(String nombre);

    // Agendas de un evento (para saber sus fechas)
    List<Agenda> findByEvento_IdEventoAndEstadoDisponibilidadNotOrderByFechaInicioAsc(
            Integer idEvento, EstadoDisponibilidad estado);

    // ¿El evento tiene agenda (no cancelada) que incluya ese día? Se usa para validar la asistencia
    List<Agenda> findByEvento_IdEventoAndFechaInicioLessThanEqualAndFechaFinGreaterThanEqualAndEstadoDisponibilidadNot(
            Integer idEvento, LocalDate dia1, LocalDate dia2, EstadoDisponibilidad estado);

    // Agendas que empiezan en cierta fecha (para los recordatorios del día anterior)
    List<Agenda> findByFechaInicioAndEstadoDisponibilidadNot(LocalDate fecha, EstadoDisponibilidad estado);

    // ¿Hay registros de agenda con este evento / este espacio? (para no borrar algo en uso)
    boolean existsByEvento_IdEvento(Integer idEvento);
    boolean existsByEspacio_IdEspacio(Integer idEspacio);

    /*
     * Control de traslape (doble reserva): cuenta las reservas del MISMO espacio
     * que se cruzan con la nueva en fechas Y en horario.
     *  - Las fechas se cruzan si: inicioExistente <= finNueva  Y  finExistente >= inicioNueva
     *  - Las horas se cruzan si:  horaInicioExistente < horaFinNueva  Y  horaFinExistente > horaInicioNueva
     * Se ignora la propia reserva (al editar) y las que están canceladas.
     */
    @Query("SELECT COUNT(a) FROM Agenda a "
         + "WHERE a.espacio.idEspacio = :idEspacio "
         + "AND a.fechaInicio <= :fechaFin "
         + "AND a.fechaFin >= :fechaInicio "
         + "AND a.horaInicio < :horaFin "
         + "AND a.horaFin > :horaInicio "
         + "AND a.estadoDisponibilidad <> :cancelado "
         + "AND (:idAgenda IS NULL OR a.idAgenda <> :idAgenda)")
    long contarTraslapes(@Param("idEspacio") Integer idEspacio,
                         @Param("fechaInicio") LocalDate fechaInicio,
                         @Param("fechaFin") LocalDate fechaFin,
                         @Param("horaInicio") LocalTime horaInicio,
                         @Param("horaFin") LocalTime horaFin,
                         @Param("cancelado") EstadoDisponibilidad cancelado,
                         @Param("idAgenda") Integer idAgenda);

    // Busca una agenda ELIMINADA (estatus 0) igual (mismo evento, espacio, fecha y hora de inicio), para reactivarla
    @Query(value = "SELECT * FROM agendas WHERE id_evento = ?1 AND id_espacio = ?2 AND fecha_inicio = ?3 "
                 + "AND hora_inicio = ?4 AND estatus = 0 LIMIT 1", nativeQuery = true)
    Agenda buscarInactiva(Integer idEvento, Integer idEspacio, LocalDate fechaInicio, LocalTime horaInicio);
}
