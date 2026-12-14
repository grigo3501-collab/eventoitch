package itch.tspw.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import itch.tspw.model.Notificacion;

public interface NotificacionRepository extends JpaRepository<Notificacion, Integer> {
    List<Notificacion> findAllByOrderByFechaEnvioDesc();
    // Las de un usuario
    List<Notificacion> findByUsuario_IdUsuarioOrderByFechaEnvioDesc(Integer idUsuario);
    // Leídas o sin leer
    List<Notificacion> findByLeidoOrderByFechaEnvioDesc(Boolean leido);
    List<Notificacion> findByUsuario_IdUsuarioAndLeidoOrderByFechaEnvioDesc(Integer idUsuario, Boolean leido);
    // Cuántas faltan por leer (para el contador del menú)
    long countByLeido(Boolean leido);
    // Cuántas le faltan por leer a un usuario
    long countByUsuario_IdUsuarioAndLeido(Integer idUsuario, Boolean leido);
    // ¿El usuario tiene notificaciones?
    boolean existsByUsuario_IdUsuario(Integer idUsuario);
}
