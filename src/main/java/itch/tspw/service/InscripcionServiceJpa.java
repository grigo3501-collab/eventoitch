package itch.tspw.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import itch.tspw.model.Agenda;
import itch.tspw.model.EstadoEvento;
import itch.tspw.model.EstadoInscripcion;
import itch.tspw.model.Evento;
import itch.tspw.model.Inscripcion;
import itch.tspw.model.Usuario;
import itch.tspw.repository.InscripcionRepository;

@Service
public class InscripcionServiceJpa implements IInscripcionService {

    @Autowired
    private InscripcionRepository inscripcionRepo;
    @Autowired
    private IEventoService eventoService;
    @Autowired
    private IUsuarioService usuarioService;
    @Autowired
    private IAgendaService agendaService;          // horarios, para revisar choques
    @Autowired
    private ICalendarioService calendarioService;  // días válidos (lunes a viernes o excepciones)
    @Autowired
    private ICodigoQrService codigoQrService;
    @Autowired
    private INotificacionService notificacionService;

    public List<Inscripcion> buscarTodas() { return inscripcionRepo.findAllByOrderByFechaInscripcionDesc(); }

    public Inscripcion buscarPorId(Integer id) { return inscripcionRepo.findById(id).orElse(null); }

    public List<Inscripcion> buscarPorEvento(Integer idEvento) {
        return inscripcionRepo.findByEvento_IdEventoOrderByFechaInscripcionAsc(idEvento);
    }

    public List<Inscripcion> buscarPorEventoYEstado(Integer idEvento, EstadoInscripcion estado) {
        return inscripcionRepo.findByEvento_IdEventoAndEstadoOrderByFechaInscripcionAsc(idEvento, estado);
    }

    public List<Inscripcion> buscarPorEstado(EstadoInscripcion estado) {
        return inscripcionRepo.findByEstadoOrderByFechaInscripcionDesc(estado);
    }

    public List<Inscripcion> buscarPorNombreUsuario(String nombre) {
        return inscripcionRepo.findByUsuario_NombreContainingIgnoreCaseOrUsuario_ApellidosContainingIgnoreCaseOrderByFechaInscripcionDesc(
                nombre, nombre);
    }

    public List<Inscripcion> buscarPorUsuario(Integer idUsuario) {
        return inscripcionRepo.findByUsuario_IdUsuarioOrderByFechaInscripcionDesc(idUsuario);
    }

    public long contarInscritos(Integer idEvento) {
        return inscripcionRepo.countByEvento_IdEventoAndEstado(idEvento, EstadoInscripcion.INSCRITO);
    }

    public long contarEnEspera(Integer idEvento) {
        return inscripcionRepo.countByEvento_IdEventoAndEstado(idEvento, EstadoInscripcion.EN_LISTA_ESPERA);
    }

    @Transactional
    public Inscripcion inscribir(Integer idEvento, Integer idUsuario) {
        Inscripcion ins = prepararNueva(idEvento, idUsuario);
        return confirmar(ins);
    }

    /*
     * El INVITADO solicita inscribirse: queda SOLICITADA y el organizador la acepta o la rechaza.
     * Se revisan las mismas reglas que al inscribir (evento activo, no repetido, sin choque de horario).
     */
    @Transactional
    public Inscripcion solicitar(Integer idEvento, Integer idUsuario) {
        Inscripcion ins = prepararNueva(idEvento, idUsuario);
        ins.setEstado(EstadoInscripcion.SOLICITADA);
        inscripcionRepo.save(ins);
        notificacionService.notificar(ins.getUsuario(), "Solicitud enviada",
                "Enviaste tu solicitud para el evento \"" + ins.getEvento().getTitulo()
                + "\". Te avisaremos cuando el organizador la revise.");
        return ins;
    }

    // El organizador acepta la solicitud: queda INSCRITO (con su QR) o EN_LISTA_ESPERA si ya no hay cupo
    @Transactional
    public Inscripcion aceptarSolicitud(Integer idInscripcion) {
        Inscripcion ins = buscarPorId(idInscripcion);
        if (ins == null || ins.getEstado() != EstadoInscripcion.SOLICITADA) {
            throw new IllegalStateException("La solicitud no existe o ya fue revisada");
        }
        Evento evento = ins.getEvento();
        if (evento.getEstado() == EstadoEvento.CANCELADO || evento.getEstado() == EstadoEvento.FINALIZADO) {
            throw new IllegalStateException("El evento está " + evento.getEstado() + " y ya no acepta inscripciones");
        }
        // Por si mientras tanto quedó inscrito en otro evento a la misma hora
        String choque = buscarChoque(evento, ins.getUsuario());
        if (choque != null) throw new IllegalStateException(choque);
        return confirmar(ins);
    }

    // El organizador rechaza la solicitud
    @Transactional
    public Inscripcion rechazarSolicitud(Integer idInscripcion) {
        Inscripcion ins = buscarPorId(idInscripcion);
        if (ins == null || ins.getEstado() != EstadoInscripcion.SOLICITADA) {
            throw new IllegalStateException("La solicitud no existe o ya fue revisada");
        }
        ins.setEstado(EstadoInscripcion.RECHAZADA);
        inscripcionRepo.save(ins);
        notificacionService.notificar(ins.getUsuario(), "Solicitud rechazada",
                "Tu solicitud para el evento \"" + ins.getEvento().getTitulo() + "\" no fue aceptada.");
        return ins;
    }

    public List<Inscripcion> buscarSolicitudes(Integer idEvento) {
        return idEvento == null
                ? inscripcionRepo.findByEstadoOrderByFechaInscripcionDesc(EstadoInscripcion.SOLICITADA)
                : inscripcionRepo.findByEvento_IdEventoAndEstadoOrderByFechaInscripcionAsc(idEvento, EstadoInscripcion.SOLICITADA);
    }

    // Revisa las reglas y prepara el registro (sin guardarlo todavía)
    private Inscripcion prepararNueva(Integer idEvento, Integer idUsuario) {
        Evento evento = idEvento == null ? null : eventoService.buscarPorId(idEvento);
        Usuario usuario = idUsuario == null ? null : usuarioService.buscarPorId(idUsuario);
        if (evento == null || usuario == null) {
            throw new IllegalStateException("Selecciona un evento y un participante válidos");
        }
        // 1) No se puede inscribir a un evento cancelado o que ya terminó
        if (evento.getEstado() == EstadoEvento.CANCELADO || evento.getEstado() == EstadoEvento.FINALIZADO) {
            throw new IllegalStateException("El evento está " + evento.getEstado() + " y ya no acepta inscripciones");
        }
        // 2) El mismo usuario no puede inscribirse (o solicitar) dos veces al mismo evento
        if (inscripcionRepo.existsByEvento_IdEventoAndUsuario_IdUsuarioAndEstadoNotIn(
                idEvento, idUsuario, EstadoInscripcion.INACTIVOS)) {
            throw new IllegalStateException(usuario.getNombreCompleto() + " ya está inscrito, en lista de espera o con solicitud enviada en este evento");
        }
        // 3) No puede estar en dos eventos a la misma hora del mismo día
        String choque = buscarChoque(evento, usuario);
        if (choque != null) throw new IllegalStateException(choque);

        // Si ya tenía una inscripción cancelada o rechazada en ese evento, se reutiliza ese registro
        Inscripcion ins = inscripcionRepo.findFirstByEvento_IdEventoAndUsuario_IdUsuarioAndEstadoIn(
                idEvento, idUsuario, EstadoInscripcion.INACTIVOS);
        if (ins == null) ins = new Inscripcion();
        ins.setEvento(evento);
        ins.setUsuario(usuario);
        ins.setFechaInscripcion(LocalDateTime.now());
        return ins;
    }

    // Deja la inscripción como INSCRITO (con QR) o EN_LISTA_ESPERA según el cupo, y avisa al usuario
    private Inscripcion confirmar(Inscripcion ins) {
        Evento evento = ins.getEvento();
        Usuario usuario = ins.getUsuario();
        // 4) Validación del límite de cupo: si ya se llenó, va a la lista de espera
        //    (si el evento no tiene cupo máximo, no hay límite)
        boolean hayCupo = evento.getCupoMaximo() == null
                || contarInscritos(evento.getIdEvento()) < evento.getCupoMaximo();
        ins.setEstado(hayCupo ? EstadoInscripcion.INSCRITO : EstadoInscripcion.EN_LISTA_ESPERA);
        inscripcionRepo.save(ins);

        if (hayCupo) {
            // Solo los inscritos reciben su código QR para entrar
            codigoQrService.generarPara(ins);
            notificacionService.notificar(usuario, "Inscripción confirmada",
                    "Quedaste INSCRITO al evento \"" + evento.getTitulo() + "\". Tu código QR ya está disponible.");
        } else {
            long lugar = contarEnEspera(evento.getIdEvento());
            notificacionService.notificar(usuario, "Estás en lista de espera",
                    "El cupo del evento \"" + evento.getTitulo() + "\" está lleno. Quedaste en el lugar "
                    + lugar + " de la lista de espera; te avisaremos si se libera un lugar.");
        }
        return ins;
    }

    @Transactional
    public Inscripcion cancelar(Integer idInscripcion) {
        Inscripcion ins = buscarPorId(idInscripcion);
        if (ins == null || EstadoInscripcion.INACTIVOS.contains(ins.getEstado())) {
            throw new IllegalStateException("La inscripción no existe o ya estaba cancelada");
        }
        boolean estabaInscrito = ins.getEstado() == EstadoInscripcion.INSCRITO;
        ins.setEstado(EstadoInscripcion.CANCELADO);
        inscripcionRepo.save(ins);
        codigoQrService.expirar(ins); // su QR deja de servir
        notificacionService.notificar(ins.getUsuario(), "Inscripción cancelada",
                "Se canceló tu inscripción al evento \"" + ins.getEvento().getTitulo() + "\".");

        // Si liberó un lugar, sube el primero de la lista de espera (el que se inscribió antes)
        if (estabaInscrito) {
            Inscripcion siguiente = inscripcionRepo.findFirstByEvento_IdEventoAndEstadoOrderByFechaInscripcionAsc(
                    ins.getEvento().getIdEvento(), EstadoInscripcion.EN_LISTA_ESPERA);
            if (siguiente != null) {
                siguiente.setEstado(EstadoInscripcion.INSCRITO);
                inscripcionRepo.save(siguiente);
                codigoQrService.generarPara(siguiente);
                notificacionService.notificar(siguiente.getUsuario(), "¡Se liberó un lugar!",
                        "Pasaste de la lista de espera a INSCRITO en el evento \""
                        + siguiente.getEvento().getTitulo() + "\". Tu código QR ya está disponible.");
                return siguiente;
            }
        }
        return null;
    }

    public boolean existePorEvento(Integer idEvento) { return inscripcionRepo.existsByEvento_IdEvento(idEvento); }

    public boolean existePorUsuario(Integer idUsuario) {
        return inscripcionRepo.existsByUsuario_IdUsuario(idUsuario);
    }

    /*
     * Revisa si el evento nuevo choca con otro evento en el que el usuario ya está inscrito
     * (o en lista de espera): mismo día y horarios que se cruzan.
     * Ej. no puede estar el día 19 a las 9:00 en el evento 1 y en el evento 2.
     * Regresa el mensaje del choque o null si no hay.
     */
    private String buscarChoque(Evento nuevo, Usuario usuario) {
        DateTimeFormatter f = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        List<Agenda> agendasNuevo = agendaService.buscarPorEvento(nuevo.getIdEvento());
        for (Inscripcion otra : inscripcionRepo.findByUsuario_IdUsuarioAndEstadoNotIn(usuario.getIdUsuario(), EstadoInscripcion.INACTIVOS)) {
            Evento ev = otra.getEvento();
            if (ev.getIdEvento().equals(nuevo.getIdEvento()) || ev.getEstado() == EstadoEvento.CANCELADO) continue;
            for (Agenda b : agendaService.buscarPorEvento(ev.getIdEvento())) {
                for (Agenda a : agendasNuevo) {
                    // ¿Los horarios se cruzan? (inicio de uno antes del fin del otro, y al revés)
                    boolean horasCruzan = a.getHoraInicio().isBefore(b.getHoraFin()) && b.getHoraInicio().isBefore(a.getHoraFin());
                    if (!horasCruzan) continue;
                    // ¿Hay algún día (válido) que tengan en común?
                    LocalDate desde = a.getFechaInicio().isAfter(b.getFechaInicio()) ? a.getFechaInicio() : b.getFechaInicio();
                    LocalDate hasta = a.getFechaFin().isBefore(b.getFechaFin()) ? a.getFechaFin() : b.getFechaFin();
                    for (LocalDate d = desde; !d.isAfter(hasta); d = d.plusDays(1)) {
                        if (calendarioService.esDiaHabil(d)) {
                            return usuario.getNombreCompleto() + " ya está inscrito en \"" + ev.getTitulo() + "\" el "
                                    + d.format(f) + " de " + b.getHoraInicio() + " a " + b.getHoraFin()
                                    + ", y se cruza con el horario de este evento";
                        }
                    }
                }
            }
        }
        return null;
    }
}
