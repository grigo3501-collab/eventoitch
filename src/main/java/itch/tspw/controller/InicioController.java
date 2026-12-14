package itch.tspw.controller;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import itch.tspw.dto.TarjetaEvento;
import itch.tspw.model.Agenda;
import itch.tspw.model.EstadoEvento;
import itch.tspw.model.EstadoInscripcion;
import itch.tspw.model.Evento;
import itch.tspw.model.Inscripcion;
import itch.tspw.model.Usuario;
import itch.tspw.security.UsuarioSesion;
import itch.tspw.service.IAgendaService;
import itch.tspw.service.ICalendarioService;
import itch.tspw.service.IEventoService;
import itch.tspw.service.IInscripcionService;

@Controller
public class InicioController {

    @Autowired
    private IEventoService eventoService;
    @Autowired
    private IAgendaService agendaService;
    @Autowired
    private IInscripcionService inscripcionService;
    @Autowired
    private ICalendarioService calendarioService;
    @Autowired
    private UsuarioSesion sesion;

    /*
     * localhost:8080/ : lo ven TODOS, aunque no hayan iniciado sesión.
     * Muestra los eventos presentes y futuros con sus fechas (sin buscador).
     */
    @GetMapping("/")
    public String inicio(Model model) {
        model.addAttribute("tarjetas", eventosPresentesYFuturos());
        return "index";
    }

    // Eventos que no están cancelados ni finalizados y cuyo último día es hoy o después
    public List<TarjetaEvento> eventosPresentesYFuturos() {
        LocalDate hoy = LocalDate.now();
        Usuario yo = sesion.getUsuario();
        List<Inscripcion> misInscripciones = yo == null ? List.of() : inscripcionService.buscarPorUsuario(yo.getIdUsuario());
        List<TarjetaEvento> tarjetas = new ArrayList<>();
        for (Evento e : eventoService.buscarTodos()) {
            if (e.getEstado() == EstadoEvento.CANCELADO || e.getEstado() == EstadoEvento.FINALIZADO) continue;
            List<Agenda> agendas = agendaService.buscarPorEvento(e.getIdEvento());
            List<LocalDate> dias = calendarioService.diasDelEvento(agendas);
            if (dias.isEmpty() || dias.get(dias.size() - 1).isBefore(hoy)) continue;
            String miEstado = misInscripciones.stream()
                    .filter(i -> i.getEvento().getIdEvento().equals(e.getIdEvento()) && i.getEstado() != EstadoInscripcion.CANCELADO)
                    .map(i -> i.getEstado().name()).findFirst().orElse(null);
            tarjetas.add(new TarjetaEvento(e, dias, agendas, inscripcionService.contarInscritos(e.getIdEvento()), miEstado));
        }
        tarjetas.sort(Comparator.comparing(TarjetaEvento::getPrimerDia));
        return tarjetas;
    }
}
