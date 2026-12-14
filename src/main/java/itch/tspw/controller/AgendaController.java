package itch.tspw.controller;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import itch.tspw.model.Agenda;
import itch.tspw.model.Espacio;
import itch.tspw.model.EstadoDisponibilidad;
import itch.tspw.model.EstadoEspacio;
import itch.tspw.model.Evento;
import itch.tspw.model.TipoUsuario;
import itch.tspw.security.UsuarioSesion;
import itch.tspw.service.IAgendaService;
import itch.tspw.service.ICalendarioService;
import itch.tspw.service.IEspacioService;
import itch.tspw.service.ICodigoQrService;
import itch.tspw.service.IEventoService;
import itch.tspw.service.INotificacionService;

@Controller
@RequestMapping("/agenda")
public class AgendaController {

    @Autowired
    private IAgendaService agendaService;
    @Autowired
    private IEventoService eventoService;   // para el combo de eventos (y el espacio de cada uno)
    @Autowired
    private INotificacionService notificacionService; // avisa a los inscritos si cambia la agenda
    @Autowired
    private ICodigoQrService codigoQrService;         // actualiza el vencimiento de los QR
    @Autowired
    private IEspacioService espacioService;           // por si el lugar del evento ya está ocupado
    @Autowired
    private ICalendarioService calendarioService;     // sábados y domingos habilitados por el administrador
    @Autowired
    private UsuarioSesion sesion;                     // para saber si quien guarda es el administrador

    // Formato de fecha para los mensajes de las notificaciones
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    /*
     * Lista la agenda. La vista tiene 3 buscadores y cada uno manda un "tipo":
     *  - tipo=fecha  : fecha1 sola = agendas que incluyen ese día; fecha1 y fecha2 = agendas que caen en el rango
     *  - tipo=hora   : hora1 sola = hora específica; hora1 y hora2 = rango de horas
     *  - tipo=nombre : buscarEn = evento (por título) o espacio (por nombre), y el texto a buscar
     */
    @GetMapping("/listaragenda")
    public String listar(@RequestParam(required = false) String tipo,
                         @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate fecha1,
                         @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate fecha2,
                         @RequestParam(required = false) @DateTimeFormat(pattern = "HH:mm") LocalTime hora1,
                         @RequestParam(required = false) @DateTimeFormat(pattern = "HH:mm") LocalTime hora2,
                         @RequestParam(required = false) String buscarEn,
                         @RequestParam(required = false) String texto,
                         Model model) {
        List<Agenda> lista;

        if ("fecha".equals(tipo) && fecha1 != null) {
            if (fecha2 == null) {
                lista = agendaService.buscarPorFecha(fecha1);
            } else if (fecha2.isBefore(fecha1)) {
                model.addAttribute("error", "La fecha final no puede ser antes de la inicial");
                lista = agendaService.buscarTodas();
            } else {
                lista = agendaService.buscarPorRangoFechas(fecha1, fecha2);
            }
        } else if ("hora".equals(tipo) && hora1 != null) {
            if (hora2 == null) {
                lista = agendaService.buscarPorHora(hora1);
            } else if (hora2.isBefore(hora1)) {
                model.addAttribute("error", "La hora final no puede ser antes de la inicial");
                lista = agendaService.buscarTodas();
            } else {
                lista = agendaService.buscarPorRangoHoras(hora1, hora2);
            }
        } else if ("nombre".equals(tipo) && texto != null && !texto.isBlank()) {
            lista = "espacio".equals(buscarEn)
                    ? agendaService.buscarPorNombreEspacio(texto.trim())
                    : agendaService.buscarPorTituloEvento(texto.trim());
        } else {
            lista = agendaService.buscarTodas();
        }

        // Se regresan los filtros para que la vista conserve lo que escribió el usuario
        model.addAttribute("agendas", lista);
        model.addAttribute("tipo", tipo);
        model.addAttribute("fecha1", fecha1);
        model.addAttribute("fecha2", fecha2);
        model.addAttribute("hora1", hora1);
        model.addAttribute("hora2", hora2);
        model.addAttribute("buscarEn", buscarEn);
        model.addAttribute("texto", texto);
        return "agenda/tablaAgenda";
    }

    // Formulario vacío para crear
    @GetMapping("/crearagenda")
    public String crear(Model model) {
        Agenda agenda = new Agenda();
        // Evento y espacio vacíos para que los combos lean evento.idEvento y espacio.idEspacio
        agenda.setEvento(new Evento());
        agenda.setEspacio(new Espacio());
        model.addAttribute("agenda", agenda);
        cargarCombos(model);
        return "agenda/formAgenda";
    }

    @GetMapping("/editaragenda/{id}")
    public String editar(@PathVariable Integer id, Model model) {
        model.addAttribute("agenda", agendaService.buscarPorId(id));
        cargarCombos(model);
        return "agenda/formAgenda";
    }

    @PostMapping("/guardar")
    public String guardar(Agenda agenda, Model model, RedirectAttributes attr) {
        String error = null;

        /*
         * El espacio NO se elige en el formulario: siempre es el que tiene registrado el evento.
         */
        if (agenda.getEvento() == null) agenda.setEvento(new Evento());
        Integer idEvento = agenda.getEvento().getIdEvento();
        Evento eventoElegido = (idEvento != null) ? eventoService.buscarPorId(idEvento) : null;
        Espacio espacio = (eventoElegido != null) ? eventoElegido.getEspacio() : null;
        agenda.setEspacio(espacio != null ? espacio : new Espacio());
        Agenda anterior = agenda.getIdAgenda() != null ? agendaService.buscarPorId(agenda.getIdAgenda()) : null;

        // 0) El evento y el espacio son obligatorios
        if (eventoElegido == null) {
            error = "Selecciona un evento";
        } else if (espacio == null) {
            error = "Selecciona el espacio (el evento \"" + eventoElegido.getTitulo() + "\" no tiene uno asignado)";
        }
        // 1) Las dos fechas son obligatorias
        else if (agenda.getFechaInicio() == null || agenda.getFechaFin() == null) {
            error = "Selecciona la fecha de inicio y la fecha de fin";
        }
        // 1.1) No se permiten sábados ni domingos (salvo los que habilitó el administrador)
        else if (!calendarioService.esDiaHabil(agenda.getFechaInicio()) || !calendarioService.esDiaHabil(agenda.getFechaFin())) {
            error = "La fecha de inicio y la de fin no pueden ser sábado ni domingo (a menos que el administrador habilite ese día)";
        }
        // 1.2) La fecha de fin no puede ser antes de la de inicio
        else if (agenda.getFechaFin().isBefore(agenda.getFechaInicio())) {
            error = "La fecha de fin no puede ser antes de la fecha de inicio";
        }
        // 2) Las horas son obligatorias y la de fin debe ser después de la de inicio
        else if (agenda.getHoraInicio() == null || agenda.getHoraFin() == null) {
            error = "Escribe la hora de inicio y la de fin";
        }
        else if (!agenda.getHoraFin().isAfter(agenda.getHoraInicio())) {
            error = "La hora de fin debe ser después de la hora de inicio";
        }
        // 2.1) No se puede agendar en el pasado (se revisa al crear, o si al editar se cambió la fecha u hora de inicio).
        //      El administrador sí puede, para cargar eventos de días pasados y probar la asistencia.
        else if (!sesion.tieneRol(TipoUsuario.ADMINISTRADOR) && cambioInicio(anterior, agenda)
                && LocalDateTime.of(agenda.getFechaInicio(), agenda.getHoraInicio()).isBefore(LocalDateTime.now())) {
            error = "No se puede agendar en una fecha u hora que ya pasó";
        }
        // 3) No se puede reservar un espacio en mantenimiento
        else if (espacio.getEstado() == EstadoEspacio.MANTENIMIENTO) {
            error = "El espacio " + espacio.getNombre() + " está en mantenimiento. Elige otro espacio";
        }
        // 4) Control de traslape: el espacio no puede tener dos reservas que se crucen en fechas y horario
        else if (agendaService.hayTraslape(agenda)) {
            error = "El espacio " + espacio.getNombre() + " ya está reservado en esas fechas y horario. "
                    + "Elige otro espacio, otras fechas u otro horario";
        }

        if (error != null) {
            model.addAttribute("error", error);
            model.addAttribute("agenda", agenda);
            cargarCombos(model);
            return "agenda/formAgenda"; // regresa al formulario con los datos escritos
        }

        boolean esEdicion = agenda.getIdAgenda() != null;
        // Si existía la misma agenda eliminada (estatus 0), el servicio la reactiva
        boolean reactivada = agendaService.guardar(agenda);

        // Los QR de los inscritos vencen el último día del evento: se recalcula con la agenda nueva
        Evento evento = eventoService.buscarPorId(agenda.getEvento().getIdEvento());
        codigoQrService.actualizarExpiracion(evento);

        // Si se modificó una agenda que ya existía, se avisa a los inscritos del evento
        if (esEdicion) {
            notificacionService.notificarInscritosDeEvento(evento,
                    "Cambio de horario: " + evento.getTitulo(),
                    "La agenda del evento \"" + evento.getTitulo() + "\" cambió. Ahora es del "
                    + agenda.getFechaInicio().format(FECHA) + " al " + agenda.getFechaFin().format(FECHA)
                    + ", de " + agenda.getHoraInicio() + " a " + agenda.getHoraFin()
                    + " (estado: " + agenda.getEstadoDisponibilidad() + ").");
        }
        attr.addFlashAttribute("msj", reactivada
                ? "La agenda ya existía y estaba eliminada: se reactivó con los datos nuevos"
                : "Agenda guardada correctamente");
        return "redirect:/agenda/listaragenda";
    }

    @GetMapping("/detalle/{id}")
    public String detalle(@PathVariable Integer id, Model model) {
        model.addAttribute("agenda", agendaService.buscarPorId(id));
        return "agenda/detalleAgenda";
    }

    @GetMapping("/eliminar")
    public String eliminar(@RequestParam Integer id, RedirectAttributes attr) {
        agendaService.eliminar(id); // borrado lógico: estatus = 0
        attr.addFlashAttribute("msj", "Agenda eliminada");
        return "redirect:/agenda/listaragenda";
    }

    // Manda al formulario las listas para los combos
    // (cada evento lleva su espacio, así el formulario lo muestra al elegir el evento)
    private void cargarCombos(Model model) {
        // Eventos para el buscador (se escribe el nombre y se van mostrando los resultados)
        List<java.util.Map<String, Object>> eventosBusqueda = new java.util.ArrayList<>();
        for (Evento e : eventoService.buscarTodos()) {
            java.util.Map<String, Object> m = new java.util.HashMap<>();
            m.put("id", e.getIdEvento());
            m.put("titulo", e.getTitulo());
            m.put("categoria", e.getCategoria() != null ? e.getCategoria().getNombre() : "");
            m.put("idEspacio", e.getEspacio() != null ? e.getEspacio().getIdEspacio() : null);
            m.put("espacio", e.getEspacio() != null ? e.getEspacio().getNombre() : "sin espacio");
            m.put("estado", String.valueOf(e.getEstado()));
            eventosBusqueda.add(m);
        }
        model.addAttribute("eventosBusqueda", eventosBusqueda);
        model.addAttribute("espacios", espacioService.buscarActivos());
        model.addAttribute("estados", EstadoDisponibilidad.values());
        // Sábados y domingos habilitados, para que el calendario los deje elegir (formato yyyy-MM-dd)
        model.addAttribute("diasHabilitados", calendarioService.fechasExcepcion().stream().map(LocalDate::toString).sorted().toList());
        model.addAttribute("hoy", LocalDate.now().toString());
    }

    // true si es nueva o si se cambió la fecha o la hora de inicio
    private boolean cambioInicio(Agenda anterior, Agenda nueva) {
        return anterior == null || !anterior.getFechaInicio().equals(nueva.getFechaInicio())
                || !anterior.getHoraInicio().equals(nueva.getHoraInicio());
    }
}
