package itch.tspw.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import itch.tspw.model.EstadoInscripcion;
import itch.tspw.model.Inscripcion;

public interface InscripcionRepository extends JpaRepository<Inscripcion, Integer> {

    // Todas, las más recientes primero
    List<Inscripcion> findAllByOrderByFechaInscripcionDesc();

    // Las de un evento, en orden de llegada (así se ve quién va primero en la lista de espera)
    List<Inscripcion> findByEvento_IdEventoOrderByFechaInscripcionAsc(Integer idEvento);

    // Las de un evento con cierto estado
    List<Inscripcion> findByEvento_IdEventoAndEstadoOrderByFechaInscripcionAsc(Integer idEvento, EstadoInscripcion estado);

    // Las que tienen cierto estado (de todos los eventos)
    List<Inscripcion> findByEstadoOrderByFechaInscripcionDesc(EstadoInscripcion estado);

    // Por nombre o apellidos del participante
    List<Inscripcion> findByUsuario_NombreContainingIgnoreCaseOrUsuario_ApellidosContainingIgnoreCaseOrderByFechaInscripcionDesc(
            String nombre, String apellidos);

    // Las de un usuario (para "Mis eventos"), las más recientes primero
    List<Inscripcion> findByUsuario_IdUsuarioOrderByFechaInscripcionDesc(Integer idUsuario);

    // Las de un usuario que siguen activas (no canceladas ni rechazadas), para revisar choques de horario
    List<Inscripcion> findByUsuario_IdUsuarioAndEstadoNotIn(Integer idUsuario, List<EstadoInscripcion> estados);

    // Cuántos inscritos tiene un evento (para validar el cupo)
    long countByEvento_IdEventoAndEstado(Integer idEvento, EstadoInscripcion estado);

    // El primero de la lista de espera (el que se inscribió antes)
    Inscripcion findFirstByEvento_IdEventoAndEstadoOrderByFechaInscripcionAsc(Integer idEvento, EstadoInscripcion estado);

    // ¿El usuario ya tiene una inscripción activa (o una solicitud) en ese evento?
    boolean existsByEvento_IdEventoAndUsuario_IdUsuarioAndEstadoNotIn(
            Integer idEvento, Integer idUsuario, List<EstadoInscripcion> estados);

    // Inscripción CANCELADA o RECHAZADA del usuario en ese evento (para reutilizarla si vuelve a inscribirse)
    Inscripcion findFirstByEvento_IdEventoAndUsuario_IdUsuarioAndEstadoIn(
            Integer idEvento, Integer idUsuario, List<EstadoInscripcion> estados);

    // Inscripciones de un evento que siguen activas (para avisarles de cambios)
    List<Inscripcion> findByEvento_IdEventoAndEstadoNotIn(Integer idEvento, List<EstadoInscripcion> estados);

    // Cuántas solicitudes hay por aceptar (para el aviso del menú)
    long countByEstado(EstadoInscripcion estado);

    // ¿Hay inscripciones con este evento / este usuario? (para no borrar algo en uso)
    boolean existsByEvento_IdEvento(Integer idEvento);
    boolean existsByUsuario_IdUsuario(Integer idUsuario);
}
