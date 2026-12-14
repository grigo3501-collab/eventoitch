package itch.tspw.service;

import java.time.LocalDateTime;
import java.util.List;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import itch.tspw.model.EstadoInscripcion;
import itch.tspw.model.Evento;
import itch.tspw.model.Inscripcion;
import itch.tspw.model.Notificacion;
import itch.tspw.model.TipoNotificacion;
import itch.tspw.model.Usuario;
import itch.tspw.repository.InscripcionRepository;
import itch.tspw.repository.NotificacionRepository;

@Service
public class NotificacionServiceJpa implements INotificacionService {

    @Autowired
    private NotificacionRepository notificacionRepo;
    @Autowired
    private InscripcionRepository inscripcionRepo;

    /*
     * El JavaMailSender solo existe si en application.properties está configurado spring.mail.host.
     * ObjectProvider permite pedirlo "si existe", así la app funciona aunque no haya correo.
     */
    @Autowired
    private ObjectProvider<JavaMailSender> mailSender;

    // Remitente de los correos (la misma cuenta de spring.mail.username)
    @Value("${spring.mail.username:}")
    private String remitente;

    public List<Notificacion> buscarTodas() { return notificacionRepo.findAllByOrderByFechaEnvioDesc(); }

    public Notificacion buscarPorId(Integer id) { return notificacionRepo.findById(id).orElse(null); }

    public List<Notificacion> buscar(Integer idUsuario, Boolean leido) {
        if (idUsuario != null && leido != null)
            return notificacionRepo.findByUsuario_IdUsuarioAndLeidoOrderByFechaEnvioDesc(idUsuario, leido);
        if (idUsuario != null) return notificacionRepo.findByUsuario_IdUsuarioOrderByFechaEnvioDesc(idUsuario);
        if (leido != null) return notificacionRepo.findByLeidoOrderByFechaEnvioDesc(leido);
        return buscarTodas();
    }

    public long contarSinLeer() { return notificacionRepo.countByLeido(false); }

    public long contarSinLeer(Integer idUsuario) { return notificacionRepo.countByUsuario_IdUsuarioAndLeido(idUsuario, false); }

    public void notificar(Usuario usuario, String titulo, String mensaje) {
        if (usuario == null) return;
        // 1) Siempre se guarda la notificación dentro del sistema
        guardarNueva(usuario, titulo, mensaje, TipoNotificacion.SISTEMA);

        // 2) Si hay servidor de correo y el usuario tiene correo, se manda también por EMAIL
        JavaMailSender sender = mailSender.getIfAvailable();
        if (sender != null && usuario.getEmail() != null && !usuario.getEmail().isBlank()) {
            try {
                SimpleMailMessage correo = new SimpleMailMessage();
                if (!remitente.isBlank()) correo.setFrom(remitente);
                correo.setTo(usuario.getEmail());
                correo.setSubject("EventoITCH - " + titulo);
                correo.setText(mensaje);
                sender.send(correo);
                guardarNueva(usuario, titulo, mensaje, TipoNotificacion.EMAIL);
            } catch (Exception e) {
                // Si el correo falla, la notificación de sistema ya quedó guardada
                System.out.println("No se pudo enviar el correo a " + usuario.getEmail() + ": " + e.getMessage());
            }
        }
    }

    public void notificarInscritosDeEvento(Evento evento, String titulo, String mensaje) {
        // A todos los que siguen activos: INSCRITO, EN_LISTA_ESPERA y SOLICITADA
        List<Inscripcion> activas = inscripcionRepo.findByEvento_IdEventoAndEstadoNotIn(
                evento.getIdEvento(), EstadoInscripcion.INACTIVOS);
        for (Inscripcion i : activas) {
            notificar(i.getUsuario(), titulo, mensaje);
        }
    }

    public void marcarLeida(Integer id) {
        Notificacion n = buscarPorId(id);
        if (n != null) {
            n.setLeido(true);
            notificacionRepo.save(n);
        }
    }

    // Borrado lógico: deleteById ejecuta el UPDATE ... SET estatus = 0 de @SQLDelete
    public void eliminar(Integer id) { notificacionRepo.deleteById(id); }

    public boolean existePorUsuario(Integer idUsuario) {
        return notificacionRepo.existsByUsuario_IdUsuario(idUsuario);
    }

    // Arma y guarda una notificación nueva
    private void guardarNueva(Usuario usuario, String titulo, String mensaje, TipoNotificacion tipo) {
        Notificacion n = new Notificacion();
        n.setUsuario(usuario);
        n.setTitulo(titulo);
        n.setMensaje(mensaje.length() > 500 ? mensaje.substring(0, 500) : mensaje);
        n.setTipo(tipo);
        n.setFechaEnvio(LocalDateTime.now());
        n.setLeido(false);
        notificacionRepo.save(n);
    }
}
