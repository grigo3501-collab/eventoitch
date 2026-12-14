package itch.tspw.controller;

import java.util.ArrayList;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import itch.tspw.model.Categoria;
import itch.tspw.model.Espacio;
import itch.tspw.model.EstadoEvento;
import itch.tspw.model.Evento;
import itch.tspw.security.UsuarioSesion;
import itch.tspw.service.IAgendaService;
import itch.tspw.service.ICategoriaService;
import itch.tspw.service.IEspacioService;
import itch.tspw.service.IEventoService;
import itch.tspw.service.IInscripcionService;
import itch.tspw.service.INotificacionService;

@Controller
@RequestMapping("/evento")
public class EventoController {

    @Autowired
    private UsuarioSesion sesion;   // para poner como organizador a quien inició sesión
    @Autowired
    private IEventoService eventoService;
    @Autowired
    private ICategoriaService categoriaService; // para llenar el combo de categorías
    @Autowired
    private IEspacioService espacioService;     // para llenar el combo de espacios
    @Autowired
    private IAgendaService agendaService;       // para revisar si el evento está en la agenda
    @Autowired
    private IInscripcionService inscripcionService; // para revisar inscripciones y mostrar el cupo
    @Autowired
    private INotificacionService notificacionService; // avisa a los inscritos si el evento cambia

    // Lista todos, o filtra por tipo: titulo, id o lugar
    @GetMapping("/listarevento")
    public String listar(@RequestParam(required = false) String tipo,
                         @RequestParam(required = false) String texto, Model model) {
        List<Evento> lista;
        if (texto == null || texto.isBlank()) {
            lista = eventoService.buscarTodos();
        } else if ("id".equals(tipo)) {
            lista = new ArrayList<>();
            try {
                Evento e = eventoService.buscarPorId(Integer.parseInt(texto.trim()));
                if (e != null) lista.add(e);
            } catch (NumberFormatException ex) {
                model.addAttribute("error", "El id debe ser un número");
            }
        } else if ("lugar".equals(tipo)) {
            lista = eventoService.buscarPorLugar(texto.trim());
        } else {
            lista = eventoService.buscarPorTitulo(texto.trim());
        }
        model.addAttribute("eventos", lista);
        model.addAttribute("tipo", tipo);
        model.addAttribute("texto", texto);
        return "evento/tablaEvento";
    }

    // Formulario vacío para crear
    @GetMapping("/creareventos")
    public String crear(Model model) {
        Evento evento = new Evento();
        // Se asignan categoría y espacio vacíos para que los combos del formulario
        // puedan leer categoria.idCategoria y espacio.idEspacio sin error
        evento.setCategoria(new Categoria());
        evento.setEspacio(new Espacio());
        // El organizador es quien inició sesión (no se puede cambiar)
        evento.setOrganizador(nombreSesion());
        model.addAttribute("evento", evento);
        cargarCombos(model);
        return "evento/formEvento";
    }

    @GetMapping("/editarevento/{id}")
    public String editar(@PathVariable Integer id, Model model) {
        model.addAttribute("evento", eventoService.buscarPorId(id));
        cargarCombos(model);
        return "evento/formEvento";
    }

    // Spring arma la categoría y el espacio a partir de categoria.idCategoria y espacio.idEspacio
    @PostMapping("/guardar")
    public String guardar(Evento evento, Model model, RedirectAttributes attr) {
        // Se quitan los espacios de más al inicio y al final del título
        if (evento.getTitulo() != null) evento.setTitulo(evento.getTitulo().trim());
        // El organizador no se escribe: al crear es quien inició sesión; al editar se conserva el que ya tenía
        if (evento.getIdEvento() == null) {
            evento.setOrganizador(nombreSesion());
        } else {
            Evento previo = eventoService.buscarPorId(evento.getIdEvento());
            evento.setOrganizador(previo != null && previo.getOrganizador() != null ? previo.getOrganizador() : nombreSesion());
        }
        // No se permite otro evento ACTIVO con el mismo título
        Evento existente = eventoService.buscarPorTituloExacto(evento.getTitulo());
        if (existente != null && !existente.getIdEvento().equals(evento.getIdEvento())) {
            model.addAttribute("error", "Ya existe un evento con el título " + evento.getTitulo());
            model.addAttribute("evento", evento);
            cargarCombos(model);
            return "evento/formEvento";
        }
        // El % de asistencia para constancia debe estar entre 0 y 100 (si viene vacío se usa 80)
        if (evento.getPorcentajeAsistencia() == null) evento.setPorcentajeAsistencia(80);
        if (evento.getPorcentajeAsistencia() < 0 || evento.getPorcentajeAsistencia() > 100) {
            model.addAttribute("error", "El porcentaje de asistencia debe estar entre 0 y 100");
            model.addAttribute("evento", evento);
            cargarCombos(model);
            return "evento/formEvento";
        }
        // Si se está editando, se guardan los datos anteriores para saber qué cambió
        String estadoAnterior = null;
        Integer espacioAnterior = null;
        if (evento.getIdEvento() != null) {
            Evento anterior = eventoService.buscarPorId(evento.getIdEvento());
            if (anterior != null) {
                estadoAnterior = String.valueOf(anterior.getEstado());
                espacioAnterior = anterior.getEspacio() != null ? anterior.getEspacio().getIdEspacio() : null;
            }
        }
        // Si existía eliminado (estatus 0), el servicio lo reactiva
        boolean reactivado = eventoService.guardar(evento);

        // Si cambió el estado (CANCELADO, REPROGRAMADO, CAMBIO_UBICACION...) o el lugar, se avisa a los inscritos
        if (estadoAnterior != null) {
            Evento guardado = eventoService.buscarPorId(evento.getIdEvento());
            boolean cambioEstado = !estadoAnterior.equals(String.valueOf(guardado.getEstado()));
            boolean cambioLugar = espacioAnterior != null && guardado.getEspacio() != null
                    && !espacioAnterior.equals(guardado.getEspacio().getIdEspacio());
            if (cambioEstado || cambioLugar) {
                String mensaje = "El evento \"" + guardado.getTitulo() + "\" tuvo cambios.";
                if (cambioEstado) mensaje += " Nuevo estado: " + guardado.getEstado() + ".";
                if (cambioLugar) mensaje += " Nuevo lugar: " + guardado.getEspacio().getNombre() + ".";
                notificacionService.notificarInscritosDeEvento(guardado, "Cambio en el evento: " + guardado.getTitulo(), mensaje);
            }
        }
        attr.addFlashAttribute("msj", reactivado
                ? "El evento ya existía y estaba eliminado: se reactivó con los datos nuevos"
                : "Evento guardado correctamente");
        return "redirect:/evento/listarevento";
    }

    @GetMapping("/detalle/{id}")
    public String detalle(@PathVariable Integer id, Model model) {
        model.addAttribute("evento", eventoService.buscarPorId(id));
        // Cuántos lugares están ocupados y cuántos esperan
        model.addAttribute("inscritos", inscripcionService.contarInscritos(id));
        model.addAttribute("enEspera", inscripcionService.contarEnEspera(id));
        return "evento/detalleEvento";
    }

    @GetMapping("/eliminar")
    public String eliminar(@RequestParam Integer id, RedirectAttributes attr) {
        // No se puede eliminar si el evento tiene agenda activa
        if (agendaService.existePorEvento(id)) {
            attr.addFlashAttribute("error", "No se puede eliminar: el evento tiene registros en la agenda");
            return "redirect:/evento/listarevento";
        }
        // Tampoco si ya tiene inscripciones
        if (inscripcionService.existePorEvento(id)) {
            attr.addFlashAttribute("error", "No se puede eliminar: el evento tiene inscripciones");
            return "redirect:/evento/listarevento";
        }
        try {
            eventoService.eliminar(id); // borrado lógico: estatus = 0
            attr.addFlashAttribute("msj", "Evento eliminado");
        } catch (DataIntegrityViolationException e) {
            attr.addFlashAttribute("error", "No se puede eliminar: el evento está en uso");
        }
        return "redirect:/evento/listarevento";
    }

    // Manda al formulario las listas para los combos (solo categorías y espacios activos)
    private void cargarCombos(Model model) {
        model.addAttribute("categorias", categoriaService.buscarActivas());
        model.addAttribute("espacios", espacioService.buscarActivos());
        model.addAttribute("estados", EstadoEvento.values());
    }

    // Nombre completo del usuario que inició sesión
    private String nombreSesion() {
        return sesion.getUsuario() != null ? sesion.getUsuario().getNombreCompleto() : null;
    }
}
