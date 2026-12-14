package itch.tspw.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.ui.Model;
import itch.tspw.model.EstadoInscripcion;
import itch.tspw.model.TipoUsuario;
import itch.tspw.model.Usuario;
import itch.tspw.repository.InscripcionRepository;
import itch.tspw.security.UsuarioSesion;
import itch.tspw.service.INotificacionService;

/*
 * @ControllerAdvice agrega datos a TODAS las vistas:
 *  - usuarioActual: el usuario que inició sesión (o null)
 *  - esAdmin, esOrganizador, esDocente, esEstudiante, esInvitado: para mostrar u ocultar opciones del menú
 *  - puedeGestionar: true para ADMINISTRADOR y ORGANIZADOR
 *  - participa: true si tiene inscripciones (al docente se le agregan "Mis eventos", "Mi QR"...)
 *  - notificacionesSinLeer: contador de la campana del menú
 */
@ControllerAdvice
public class DatosGlobalesAdvice {

    @Autowired
    private INotificacionService notificacionService;
    @Autowired
    private UsuarioSesion sesion;
    @Autowired
    private InscripcionRepository inscripcionRepo;

    @ModelAttribute
    public void datosDeSesion(Model model) {
        Usuario u = sesion.getUsuario();
        String rol = u != null ? u.getRol() : "";
        boolean admin = TipoUsuario.ADMINISTRADOR.equals(rol);
        boolean org = TipoUsuario.ORGANIZADOR.equals(rol);
        model.addAttribute("usuarioActual", u);
        model.addAttribute("rolActual", rol);
        model.addAttribute("esAdmin", admin);
        model.addAttribute("esOrganizador", org);
        model.addAttribute("esDocente", TipoUsuario.DOCENTE.equals(rol));
        model.addAttribute("esEstudiante", TipoUsuario.ESTUDIANTE.equals(rol));
        model.addAttribute("esInvitado", TipoUsuario.INVITADO.equals(rol));
        model.addAttribute("puedeGestionar", admin || org);
        model.addAttribute("participa", u != null
                && !inscripcionRepo.findByUsuario_IdUsuarioAndEstadoNotIn(u.getIdUsuario(), EstadoInscripcion.INACTIVOS).isEmpty());
        // Solicitudes de invitados que esperan respuesta (para el aviso en el menú del organizador)
        model.addAttribute("solicitudesPendientes", (admin || org) ? inscripcionRepo.countByEstado(EstadoInscripcion.SOLICITADA) : 0L);

        // Campana: el organizador y el administrador ven todas las sin leer; el estudiante, solo las suyas
        long sinLeer = 0;
        if (admin || org) sinLeer = notificacionService.contarSinLeer();
        else if (u != null && TipoUsuario.ESTUDIANTE.equals(rol)) sinLeer = notificacionService.contarSinLeer(u.getIdUsuario());
        model.addAttribute("notificacionesSinLeer", sinLeer);
    }
}
