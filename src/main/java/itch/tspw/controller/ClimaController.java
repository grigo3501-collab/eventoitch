package itch.tspw.controller;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.util.UriUtils;
import itch.tspw.model.Clima;
import itch.tspw.model.DecisionClima;
import itch.tspw.model.Espacio;
import itch.tspw.service.IClimaService;
import itch.tspw.service.IEspacioService;
import itch.tspw.service.IEventoService;

@Controller
@RequestMapping("/clima")
public class ClimaController {

    @Autowired
    private IClimaService climaService;
    @Autowired
    private IEventoService eventoService;   // para el combo de eventos
    @Autowired
    private IEspacioService espacioService; // para elegir otro espacio si se cambia la ubicación

    // Historial de consultas; se puede filtrar por evento y/o solo las que tienen riesgo
    @GetMapping("/listarclima")
    public String listar(@RequestParam(required = false) Integer idEvento,
                         @RequestParam(required = false) Boolean soloRiesgo, Model model) {
        model.addAttribute("climas", climaService.buscar(idEvento, soloRiesgo));
        model.addAttribute("eventos", eventoService.buscarTodos());
        model.addAttribute("idEvento", idEvento);
        model.addAttribute("soloRiesgo", soloRiesgo);
        return "clima/tablaClima";
    }

    // Formulario para consultar el clima (puede llegar el evento ya elegido desde el detalle del evento)
    @GetMapping("/consultar")
    public String formConsultar(@RequestParam(required = false) Integer idEvento, Model model) {
        model.addAttribute("idEvento", idEvento);
        model.addAttribute("ciudad", climaService.getCiudadPredeterminada());
        cargarDatos(model);
        return "clima/formClima";
    }

    // Llama a la API del clima, guarda el resultado y muestra el detalle
    @PostMapping("/consultar")
    public String consultar(@RequestParam(required = false) Integer idEvento,
                            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate fecha,
                            @RequestParam(required = false) String ciudad,
                            Model model, RedirectAttributes attr) {
        try {
            Clima c = climaService.consultar(idEvento, fecha, ciudad);
            if (Boolean.TRUE.equals(c.getAlertaRiesgo())) {
                attr.addFlashAttribute("aviso", "Evento en riesgo por condiciones meteorológicas");
            } else {
                attr.addFlashAttribute("msj", "Pronóstico consultado correctamente");
            }
            return "redirect:/clima/detalle/" + c.getIdClima();
        } catch (IllegalStateException e) {
            // Regresa al formulario con el error y lo que había escrito el usuario
            model.addAttribute("error", e.getMessage());
            model.addAttribute("idEvento", idEvento);
            model.addAttribute("fecha", fecha);
            model.addAttribute("ciudad", ciudad);
            cargarDatos(model);
            return "clima/formClima";
        }
    }

    @GetMapping("/detalle/{id}")
    public String detalle(@PathVariable Integer id, Model model) {
        Clima c = climaService.buscarPorId(id);
        model.addAttribute("clima", c);
        // Espacios a los que se puede mover el evento (todos menos el actual)
        List<Espacio> espacios = new ArrayList<>(espacioService.buscarActivos());
        if (c != null && c.getEvento().getEspacio() != null) {
            Integer actual = c.getEvento().getEspacio().getIdEspacio();
            espacios.removeIf(e -> e.getIdEspacio().equals(actual));
        }
        model.addAttribute("espacios", espacios);
        model.addAttribute("decisiones", new DecisionClima[] {
                DecisionClima.MANTENER, DecisionClima.CAMBIAR_UBICACION, DecisionClima.REPROGRAMAR, DecisionClima.CANCELAR });
        cargarDatos(model);
        return "clima/detalleClima";
    }

    // El organizador decide qué hacer con el evento en riesgo
    @PostMapping("/decidir")
    public String decidir(@RequestParam Integer idClima,
                          @RequestParam(required = false) DecisionClima decision,
                          @RequestParam(required = false) Integer idEspacio,
                          RedirectAttributes attr) {
        try {
            Clima c = climaService.decidir(idClima, decision, idEspacio);
            String titulo = c.getEvento().getTitulo();
            switch (decision) {
                case MANTENER -> attr.addFlashAttribute("msj", "Se mantiene el evento \"" + titulo + "\" (estado MANTENIDO)");
                case CAMBIAR_UBICACION -> attr.addFlashAttribute("msj", "El evento \"" + titulo + "\" se cambió a "
                        + c.getEvento().getEspacio().getNombre() + " y se avisó a los inscritos");
                case CANCELAR -> attr.addFlashAttribute("msj", "El evento \"" + titulo + "\" se canceló y se avisó a los inscritos");
                case REPROGRAMAR -> {
                    // Se manda a la agenda del evento para que ponga las nuevas fechas
                    attr.addFlashAttribute("msj", "El evento \"" + titulo + "\" quedó REPROGRAMADO y se avisó a los inscritos. "
                            + "Ahora edita su agenda con las nuevas fechas");
                    return "redirect:/agenda/listaragenda?tipo=nombre&buscarEn=evento&texto="
                            + UriUtils.encodeQueryParam(titulo, "UTF-8");
                }
                default -> { }
            }
        } catch (IllegalStateException e) {
            attr.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/clima/detalle/" + idClima;
    }

    @GetMapping("/eliminar")
    public String eliminar(@RequestParam Integer id, RedirectAttributes attr) {
        climaService.eliminar(id); // borrado lógico: estatus = 0
        attr.addFlashAttribute("msj", "Consulta del clima eliminada");
        return "redirect:/clima/listarclima";
    }

    // Datos que usan las vistas: lista de eventos y los límites de riesgo
    private void cargarDatos(Model model) {
        model.addAttribute("eventos", eventoService.buscarTodos());
        model.addAttribute("umbralLluvia", climaService.getUmbralLluvia());
        model.addAttribute("umbralViento", climaService.getUmbralViento());
    }
}
