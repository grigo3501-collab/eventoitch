package itch.tspw.controller;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import itch.tspw.model.Asistencia;
import itch.tspw.model.TipoUsuario;
import itch.tspw.security.UsuarioSesion;
import itch.tspw.service.ICalendarioService;
import itch.tspw.model.EstadoInscripcion;
import itch.tspw.model.Inscripcion;
import itch.tspw.service.IAgendaService;
import itch.tspw.service.IAsistenciaService;
import itch.tspw.service.IEventoService;
import itch.tspw.service.IInscripcionService;

@Controller
@RequestMapping("/asistencia")
public class AsistenciaController {

    @Autowired
    private IAsistenciaService asistenciaService;
    @Autowired
    private IEventoService eventoService;
    @Autowired
    private IInscripcionService inscripcionService;
    @Autowired
    private IAgendaService agendaService; // para saber qué días dura el evento
    @Autowired
    private ICalendarioService calendarioService; // días válidos (lunes a viernes o excepciones)
    @Autowired
    private UsuarioSesion sesion;                 // para saber si es ADMINISTRADOR

    /*
     * Lista las asistencias; se puede filtrar por evento y/o por día,
     * o buscar por nombre del alumno (lo usa el DOCENTE para ver la asistencia de sus alumnos)
     */
    @GetMapping("/listarasistencia")
    public String listar(@RequestParam(required = false) Integer idEvento,
                         @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate dia,
                         @RequestParam(required = false) String nombre,
                         Model model) {
        if (nombre != null && !nombre.isBlank()) {
            model.addAttribute("asistencias", asistenciaService.buscarPorNombre(nombre.trim()));
        } else {
            model.addAttribute("asistencias", asistenciaService.buscar(idEvento, dia));
        }
        model.addAttribute("nombre", nombre);
        model.addAttribute("eventos", eventoService.buscarTodos());
        model.addAttribute("idEvento", idEvento);
        model.addAttribute("dia", dia);
        return "asistencia/tablaAsistencia";
    }

    /*
     * Lista de asistencia de un evento, como en el pizarrón:
     * una fila por estudiante inscrito y una columna por cada día que dura el evento.
     */
    @GetMapping("/porevento")
    public String porEvento(@RequestParam(required = false) Integer idEvento, Model model) {
        model.addAttribute("eventos", eventoService.buscarTodos());
        model.addAttribute("idEvento", idEvento);
        if (idEvento != null) {
            // 1) Los días del evento: de lunes a viernes (y los fines de semana habilitados) entre fechaInicio y fechaFin
            List<LocalDate> dias = calendarioService.diasDelEvento(agendaService.buscarPorEvento(idEvento));
            // 2) Los participantes inscritos (los cancelados y los de lista de espera no cuentan)
            List<Inscripcion> inscritos = inscripcionService.buscarPorEventoYEstado(idEvento, EstadoInscripcion.INSCRITO);

            // 3) Las asistencias del evento en un mapa "idInscripcion|fecha" -> asistencia,
            //    para que la vista encuentre rápido la de cada estudiante en cada día
            Map<String, Asistencia> mapa = new HashMap<>();
            Map<Integer, Integer> totales = new HashMap<>(); // días que asistió cada inscripción
            for (Asistencia a : asistenciaService.buscar(idEvento, null)) {
                Integer idIns = a.getInscripcion().getIdInscripcion();
                mapa.put(idIns + "|" + a.getFechaHoraEntrada().toLocalDate(), a);
                if (Boolean.TRUE.equals(a.getAsistio())) totales.merge(idIns, 1, Integer::sum);
            }
            model.addAttribute("evento", eventoService.buscarPorId(idEvento));
            model.addAttribute("dias", dias); // ya ordenados del primer al último día
            model.addAttribute("agendas", agendaService.buscarPorEvento(idEvento)); // para mostrar la hora de inicio y fin
            model.addAttribute("inscritos", inscritos);
            model.addAttribute("mapa", mapa);
            model.addAttribute("totales", totales);
        }
        return "asistencia/listaAsistenciaEvento";
    }

    // Pantalla para escanear el QR (con la cámara o pegando el código)
    @GetMapping("/escanear")
    public String escanear() {
        return "asistencia/escanearAsistencia";
    }

    // Recibe el código leído del QR y registra la entrada
    @PostMapping("/registrarqr")
    public String registrarQr(@RequestParam String codigo, RedirectAttributes attr) {
        try {
            Asistencia a = asistenciaService.registrarPorQr(codigo);
            attr.addFlashAttribute("msj", "Entrada registrada: " + a.getUsuario().getNombreCompleto()
                    + " - " + a.getEvento().getTitulo());
        } catch (IllegalStateException e) {
            attr.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/asistencia/escanear";
    }

    // Formulario de registro manual
    @GetMapping("/crearasistencia")
    public String crear(Model model) {
        model.addAttribute("fechaHora", LocalDateTime.now().withSecond(0).withNano(0));
        model.addAttribute("asistio", true);
        cargarCombos(model);
        return "asistencia/formAsistencia";
    }

    @PostMapping("/guardar")
    public String guardar(@RequestParam(required = false) Integer idInscripcion,
                          @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm") LocalDateTime fechaHora,
                          @RequestParam(defaultValue = "false") Boolean asistio,
                          Model model, RedirectAttributes attr) {
        try {
            // Solo el ADMINISTRADOR puede registrar otro día (por ejemplo, días pasados)
            asistenciaService.registrarManual(idInscripcion, fechaHora, asistio, sesion.tieneRol(TipoUsuario.ADMINISTRADOR));
            attr.addFlashAttribute("msj", "Asistencia registrada correctamente");
            return "redirect:/asistencia/listarasistencia";
        } catch (IllegalStateException e) {
            model.addAttribute("error", e.getMessage());
            model.addAttribute("idInscripcion", idInscripcion);
            model.addAttribute("fechaHora", fechaHora);
            model.addAttribute("asistio", asistio);
            cargarCombos(model);
            return "asistencia/formAsistencia";
        }
    }

    // Solo ADMINISTRADOR: formulario para corregir una asistencia
    @GetMapping("/editar/{id}")
    public String editar(@PathVariable Integer id, Model model, RedirectAttributes attr) {
        Asistencia a = asistenciaService.buscarPorId(id);
        if (a == null) {
            attr.addFlashAttribute("error", "La asistencia no existe");
            return "redirect:/asistencia/listarasistencia";
        }
        model.addAttribute("asistencia", a);
        return "asistencia/editarAsistencia";
    }

    @PostMapping("/actualizar")
    public String actualizar(@RequestParam Integer idAsistencia,
                             @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm") LocalDateTime fechaHora,
                             @RequestParam(defaultValue = "false") Boolean asistio,
                             Model model, RedirectAttributes attr) {
        try {
            asistenciaService.editar(idAsistencia, fechaHora, asistio);
            attr.addFlashAttribute("msj", "Asistencia actualizada");
            return "redirect:/asistencia/listarasistencia";
        } catch (IllegalStateException e) {
            model.addAttribute("error", e.getMessage());
            model.addAttribute("asistencia", asistenciaService.buscarPorId(idAsistencia));
            return "asistencia/editarAsistencia";
        }
    }

    @GetMapping("/eliminar")
    public String eliminar(@RequestParam Integer id, RedirectAttributes attr) {
        asistenciaService.eliminar(id); // borrado lógico: estatus = 0
        attr.addFlashAttribute("msj", "Asistencia eliminada");
        return "redirect:/asistencia/listarasistencia";
    }

    // Solo las inscripciones con estado INSCRITO pueden registrar asistencia
    private void cargarCombos(Model model) {
        model.addAttribute("inscripciones", inscripcionService.buscarPorEstado(EstadoInscripcion.INSCRITO));
    }
}
