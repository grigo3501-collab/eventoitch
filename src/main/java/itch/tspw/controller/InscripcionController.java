package itch.tspw.controller;

import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import itch.tspw.model.EstadoEvento;
import itch.tspw.model.EstadoInscripcion;
import itch.tspw.model.Evento;
import itch.tspw.model.Inscripcion;
import itch.tspw.model.Agenda;
import itch.tspw.service.IAgendaService;
import itch.tspw.service.IAsistenciaService;
import itch.tspw.service.ICodigoQrService;
import itch.tspw.service.IUsuarioService;
import itch.tspw.model.TipoUsuario;
import itch.tspw.security.UsuarioSesion;
import itch.tspw.service.IEventoService;
import itch.tspw.service.IInscripcionService;

@Controller
@RequestMapping("/inscripcion")
public class InscripcionController {

    @Autowired
    private IInscripcionService inscripcionService;
    @Autowired
    private IEventoService eventoService;         // combo de eventos
    @Autowired
    private IUsuarioService usuarioService;       // combo de participantes
    @Autowired
    private UsuarioSesion sesion;                 // para saber si es ADMINISTRADOR u ORGANIZADOR
    @Autowired
    private ICodigoQrService codigoQrService;     // QR en el detalle
    @Autowired
    private IAsistenciaService asistenciaService; // asistencias en el detalle
    @Autowired
    private IAgendaService agendaService;         // fechas de los eventos en el combo

    /*
     * Lista las inscripciones. Filtros opcionales:
     *  - idEvento: solo las de ese evento (y se muestra cuántos lugares quedan)
     *  - estado: INSCRITO, CANCELADO o EN_LISTA_ESPERA
     *  - nombre: parte del nombre o apellidos del participante
     */
    @GetMapping("/listarinscripcion")
    public String listar(@RequestParam(required = false) Integer idEvento,
                         @RequestParam(required = false) EstadoInscripcion estado,
                         @RequestParam(required = false) String nombre, Model model) {
        List<Inscripcion> lista;
        if (nombre != null && !nombre.isBlank()) {
            lista = inscripcionService.buscarPorNombreUsuario(nombre.trim());
        } else if (idEvento != null && estado != null) {
            lista = inscripcionService.buscarPorEventoYEstado(idEvento, estado);
        } else if (idEvento != null) {
            lista = inscripcionService.buscarPorEvento(idEvento);
        } else if (estado != null) {
            lista = inscripcionService.buscarPorEstado(estado);
        } else {
            lista = inscripcionService.buscarTodas();
        }

        // Si se eligió un evento, se manda el resumen del cupo
        if (idEvento != null) {
            Evento evento = eventoService.buscarPorId(idEvento);
            model.addAttribute("eventoSel", evento);
            model.addAttribute("inscritos", inscripcionService.contarInscritos(idEvento));
            model.addAttribute("enEspera", inscripcionService.contarEnEspera(idEvento));
        }
        model.addAttribute("inscripciones", lista);
        model.addAttribute("eventos", eventoService.buscarTodos());
        model.addAttribute("estados", EstadoInscripcion.values());
        model.addAttribute("idEvento", idEvento);
        model.addAttribute("estado", estado);
        model.addAttribute("nombre", nombre);
        return "inscripcion/tablaInscripcion";
    }

    // Formulario: elegir evento y participante (se puede llegar con el evento ya elegido)
    @GetMapping("/crearinscripcion")
    public String crear(@RequestParam(required = false) Integer idEvento, Model model) {
        model.addAttribute("idEvento", idEvento);
        cargarCombos(model);
        return "inscripcion/formInscripcion";
    }

    // Inscribe: el servicio decide si queda INSCRITO o EN_LISTA_ESPERA según el cupo
    @PostMapping("/guardar")
    public String guardar(@RequestParam(required = false) Integer idEvento, @RequestParam(required = false) Integer idUsuario,
                          Model model, RedirectAttributes attr) {
        try {
            // El ORGANIZADOR solo inscribe a docentes e invitados (los estudiantes se inscriben solos)
            if (!sesion.tieneRol(TipoUsuario.ADMINISTRADOR) && participantesPermitidos().stream()
                    .noneMatch(u -> u.getIdUsuario().equals(idUsuario))) {
                throw new IllegalStateException("Como organizador solo puedes inscribir a docentes e invitados");
            }
            Inscripcion ins = inscripcionService.inscribir(idEvento, idUsuario);
            if (ins.getEstado() == EstadoInscripcion.INSCRITO) {
                attr.addFlashAttribute("msj", ins.getUsuario().getNombreCompleto() + " quedó INSCRITO y se generó su código QR");
            } else {
                attr.addFlashAttribute("aviso", "El cupo está lleno: " + ins.getUsuario().getNombreCompleto()
                        + " quedó EN LISTA DE ESPERA");
            }
            return "redirect:/inscripcion/detalle/" + ins.getIdInscripcion();
        } catch (IllegalStateException e) {
            // Regresa al formulario con el error y lo que se había elegido
            model.addAttribute("error", e.getMessage());
            model.addAttribute("idEvento", idEvento);
            model.addAttribute("idUsuario", idUsuario);
            cargarCombos(model);
            return "inscripcion/formInscripcion";
        }
    }

    // Detalle: datos, código QR y asistencias registradas
    @GetMapping("/detalle/{id}")
    public String detalle(@PathVariable Integer id, Model model) {
        model.addAttribute("inscripcion", inscripcionService.buscarPorId(id));
        model.addAttribute("qr", codigoQrService.buscarPorInscripcion(id));
        model.addAttribute("asistencias", asistenciaService.buscarPorInscripcion(id));
        return "inscripcion/detalleInscripcion";
    }

    // Solicitudes enviadas por invitados (de todos los eventos o de uno)
    @GetMapping("/solicitudes")
    public String solicitudes(@RequestParam(required = false) Integer idEvento, Model model) {
        model.addAttribute("solicitudes", inscripcionService.buscarSolicitudes(idEvento));
        model.addAttribute("eventos", eventoService.buscarTodos());
        model.addAttribute("idEvento", idEvento);
        return "inscripcion/solicitudes";
    }

    // Aceptar: queda INSCRITO (con su QR) o EN_LISTA_ESPERA si ya no hay cupo
    @PostMapping("/aceptar")
    public String aceptar(@RequestParam Integer id, @RequestParam(required = false) Integer idEvento, RedirectAttributes attr) {
        try {
            Inscripcion ins = inscripcionService.aceptarSolicitud(id);
            attr.addFlashAttribute("msj", "Solicitud aceptada: " + ins.getUsuario().getNombreCompleto() + " quedó " + ins.getEstado()
                    + (ins.getEstado() == EstadoInscripcion.INSCRITO ? " y se generó su código QR" : ""));
        } catch (IllegalStateException e) {
            attr.addFlashAttribute("error", e.getMessage());
        }
        return idEvento == null ? "redirect:/inscripcion/solicitudes" : "redirect:/inscripcion/solicitudes?idEvento=" + idEvento;
    }

    @PostMapping("/rechazar")
    public String rechazar(@RequestParam Integer id, @RequestParam(required = false) Integer idEvento, RedirectAttributes attr) {
        try {
            Inscripcion ins = inscripcionService.rechazarSolicitud(id);
            attr.addFlashAttribute("msj", "Solicitud de " + ins.getUsuario().getNombreCompleto() + " rechazada");
        } catch (IllegalStateException e) {
            attr.addFlashAttribute("error", e.getMessage());
        }
        return idEvento == null ? "redirect:/inscripcion/solicitudes" : "redirect:/inscripcion/solicitudes?idEvento=" + idEvento;
    }

    // Cancela: si estaba inscrito, sube el primero de la lista de espera
    @GetMapping("/cancelar")
    public String cancelar(@RequestParam Integer id, RedirectAttributes attr) {
        try {
            Inscripcion promovida = inscripcionService.cancelar(id);
            String msj = "Inscripción cancelada";
            if (promovida != null) {
                msj += ". " + promovida.getUsuario().getNombreCompleto() + " pasó de la lista de espera a INSCRITO";
            }
            attr.addFlashAttribute("msj", msj);
        } catch (IllegalStateException e) {
            attr.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/inscripcion/listarinscripcion";
    }

    // Solo los eventos que aceptan inscripciones y los participantes que puede inscribir
    private void cargarCombos(Model model) {
        List<Evento> eventos = eventoService.buscarTodos().stream()
                .filter(e -> e.getEstado() != EstadoEvento.CANCELADO && e.getEstado() != EstadoEvento.FINALIZADO)
                .toList();
        model.addAttribute("eventos", eventos);
        model.addAttribute("etiquetas", etiquetas(eventos));
        model.addAttribute("participantes", participantesPermitidos());
    }

    /*
     * A quién puede inscribir quien tiene la sesión:
     *  - ADMINISTRADOR: a cualquier usuario activo.
     *  - ORGANIZADOR: solo a DOCENTES e INVITADOS (el estudiante se inscribe solo desde el inicio).
     */
    private List<itch.tspw.model.Usuario> participantesPermitidos() {
        if (sesion.tieneRol(TipoUsuario.ADMINISTRADOR)) return usuarioService.buscarActivos();
        return usuarioService.buscarActivosPorTipos(List.of(TipoUsuario.DOCENTE, TipoUsuario.INVITADO));
    }

    /*
     * Texto de cada evento en el combo: título, fecha de inicio, espacio y cupo.
     * Así se distinguen dos eventos que se llaman igual.
     * Ej. "Taller de Java - 16/11/2026 - Auditorio (cupo: 30)"
     */
    private Map<Integer, String> etiquetas(List<Evento> eventos) {
        DateTimeFormatter f = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        Map<Integer, String> mapa = new HashMap<>();
        for (Evento e : eventos) {
            String fecha = agendaService.buscarPorEvento(e.getIdEvento()).stream()
                    .map(Agenda::getFechaInicio).min(java.util.Comparator.naturalOrder())
                    .map(d -> d.format(f)).orElse("sin fecha");
            String espacio = e.getEspacio() != null ? e.getEspacio().getNombre() : "sin espacio";
            String cupo = e.getCupoMaximo() != null ? String.valueOf(e.getCupoMaximo()) : "sin límite";
            mapa.put(e.getIdEvento(), e.getTitulo() + " - " + fecha + " - " + espacio + " (cupo: " + cupo + ")");
        }
        return mapa;
    }
}
