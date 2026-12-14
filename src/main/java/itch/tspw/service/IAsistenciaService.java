package itch.tspw.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import itch.tspw.model.Asistencia;

public interface IAsistenciaService {
    List<Asistencia> buscarTodas();
    Asistencia buscarPorId(Integer id);
    // Filtra por evento y/o por día (si un filtro viene en null, no se aplica)
    List<Asistencia> buscar(Integer idEvento, LocalDate dia);
    List<Asistencia> buscarPorInscripcion(Integer idInscripcion);
    // Las asistencias de un usuario ("Mi asistencia")
    List<Asistencia> buscarPorUsuario(Integer idUsuario);
    // Busca por nombre o apellidos del participante (el docente busca a sus alumnos)
    List<Asistencia> buscarPorNombre(String nombre);
    /*
     * Registra la entrada leyendo el código del QR. Valida que el QR exista, no esté vencido,
     * que la inscripción siga INSCRITO, que el evento se realice hoy, que ya se haya abierto
     * la asistencia (30 minutos antes de la hora de inicio), que no se haya cerrado (hora de fin)
     * y que no haya entrado ya hoy. Lanza IllegalStateException con el motivo si algo falla.
     */
    Asistencia registrarPorQr(String codigoHash);
    /*
     * Registro manual (mismas validaciones, pero sin QR).
     *  - libre = false (ORGANIZADOR): solo el día de hoy y dentro del horario de asistencia.
     *  - libre = true (ADMINISTRADOR): puede registrar cualquier día del evento, incluso días pasados.
     */
    Asistencia registrarManual(Integer idInscripcion, LocalDateTime fechaHora, Boolean asistio, boolean libre);
    // El ADMINISTRADOR corrige una asistencia (fecha/hora y si asistió)
    Asistencia editar(Integer idAsistencia, LocalDateTime fechaHora, Boolean asistio);
    void eliminar(Integer id);
    boolean existePorEvento(Integer idEvento);
    boolean existePorInscripcion(Integer idInscripcion);
}
