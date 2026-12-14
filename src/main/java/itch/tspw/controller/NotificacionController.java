package itch.tspw.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import itch.tspw.model.Usuario;
import itch.tspw.model.Evento;
import itch.tspw.service.IUsuarioService;
import itch.tspw.service.IEventoService;
import itch.tspw.service.INotificacionService;

@Controller
@RequestMapping("/notificacion")
public class NotificacionController {

    @Autowired
    private INotificacionService notificacionService;
    @Autowired
    private IUsuarioService usuarioService;
    @Autowired
    private IEventoService eventoService;

    // Lista las notificaciones; filtros opcionales por usuario y por leídas / sin leer
    @GetMapping("/listarnotificacion")
    public String listar(@RequestParam(required = false) Integer idUsuario,
                         @RequestParam(required = false) Boolean leido, Model model) {
        model.addAttribute("notificaciones", notificacionService.buscar(idUsuario, leido));
        model.addAttribute("usuarios", usuarioService.buscarActivos());
        model.addAttribute("idUsuario", idUsuario);
        model.addAttribute("leido", leido);
        return "notificacion/tablaNotificacion";
    }

    // Formulario para mandar un aviso a mano (a un usuario o a todos los inscritos de un evento)
    @GetMapping("/crearnotificacion")
    public String crear(Model model) {
        cargarCombos(model);
        return "notificacion/formNotificacion";
    }

    @PostMapping("/guardar")
    public String guardar(@RequestParam(required = false) Integer idUsuario,
                          @RequestParam(required = false) Integer idEvento,
                          @RequestParam String titulo, @RequestParam String mensaje,
                          Model model, RedirectAttributes attr) {
        if (idEvento != null) {
            Evento evento = eventoService.buscarPorId(idEvento);
            notificacionService.notificarInscritosDeEvento(evento, titulo, mensaje);
            attr.addFlashAttribute("msj", "Notificación enviada a los inscritos de \"" + evento.getTitulo() + "\"");
        } else if (idUsuario != null) {
            Usuario usuario = usuarioService.buscarPorId(idUsuario);
            notificacionService.notificar(usuario, titulo, mensaje);
            attr.addFlashAttribute("msj", "Notificación enviada a " + usuario.getNombreCompleto());
        } else {
            model.addAttribute("error", "Elige un usuario o un evento");
            model.addAttribute("titulo", titulo);
            model.addAttribute("mensaje", mensaje);
            cargarCombos(model);
            return "notificacion/formNotificacion";
        }
        return "redirect:/notificacion/listarnotificacion";
    }

    // Marca como leída y regresa a la lista
    @GetMapping("/leer")
    public String leer(@RequestParam Integer id) {
        notificacionService.marcarLeida(id);
        return "redirect:/notificacion/listarnotificacion";
    }

    @GetMapping("/eliminar")
    public String eliminar(@RequestParam Integer id, RedirectAttributes attr) {
        notificacionService.eliminar(id); // borrado lógico: estatus = 0
        attr.addFlashAttribute("msj", "Notificación eliminada");
        return "redirect:/notificacion/listarnotificacion";
    }

    private void cargarCombos(Model model) {
        model.addAttribute("usuarios", usuarioService.buscarActivos());
        model.addAttribute("eventos", eventoService.buscarTodos());
    }
}
