package itch.tspw.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import itch.tspw.model.Agenda;
import itch.tspw.model.Asistencia;
import itch.tspw.model.CodigoQr;
import itch.tspw.model.EstadoInscripcion;
import itch.tspw.model.Inscripcion;
import itch.tspw.model.MetodoValidacion;
import itch.tspw.repository.AsistenciaRepository;

@Service
public class AsistenciaServiceJpa implements IAsistenciaService {

    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm");
    // Minutos antes de la hora de inicio en que se abre la asistencia
    private static final int MINUTOS_ANTES = 30;

    @Autowired
    private AsistenciaRepository asistenciaRepo;
    @Autowired
    private IInscripcionService inscripcionService;
    @Autowired
    private ICodigoQrService codigoQrService;
    @Autowired
    private IAgendaService agendaService;

    public List<Asistencia> buscarTodas() { return asistenciaRepo.findAllByOrderByFechaHoraEntradaDesc(); }

    public Asistencia buscarPorId(Integer id) { return asistenciaRepo.findById(id).orElse(null); }

    public List<Asistencia> buscar(Integer idEvento, LocalDate dia) {
        if (idEvento != null && dia != null)
            return asistenciaRepo.findByEvento_IdEventoAndFechaHoraEntradaBetweenOrderByFechaHoraEntradaDesc(
                    idEvento, inicioDelDia(dia), finDelDia(dia));
        if (idEvento != null) return asistenciaRepo.findByEvento_IdEventoOrderByFechaHoraEntradaDesc(idEvento);
        if (dia != null)
            return asistenciaRepo.findByFechaHoraEntradaBetweenOrderByFechaHoraEntradaDesc(inicioDelDia(dia), finDelDia(dia));
        return buscarTodas();
    }

    public List<Asistencia> buscarPorInscripcion(Integer idInscripcion) {
        return asistenciaRepo.findByInscripcion_IdInscripcionOrderByFechaHoraEntradaAsc(idInscripcion);
    }

    public List<Asistencia> buscarPorUsuario(Integer idUsuario) {
        return asistenciaRepo.findByUsuario_IdUsuarioOrderByFechaHoraEntradaDesc(idUsuario);
    }

    public List<Asistencia> buscarPorNombre(String nombre) {
        return asistenciaRepo.findByUsuario_NombreContainingIgnoreCaseOrUsuario_ApellidosContainingIgnoreCaseOrderByFechaHoraEntradaDesc(
                nombre, nombre);
    }

    @Transactional
    public Asistencia registrarPorQr(String codigoHash) {
        CodigoQr qr = codigoQrService.buscarPorHash(codigoHash == null ? "" : codigoHash.trim());
        // 1) El código debe existir
        if (qr == null) {
            throw new IllegalStateException("Código QR no válido: no corresponde a ninguna inscripción");
        }
        // 2) No debe estar vencido
        if (qr.isExpirado()) {
            throw new IllegalStateException("El código QR ya expiró");
        }
        Asistencia a = registrar(qr.getInscripcion(), LocalDateTime.now(), true, MetodoValidacion.QR, false);
        // 3) Se marca que el QR ya se usó (sigue sirviendo los demás días del evento)
        qr.setFueUsado(true);
        codigoQrService.guardar(qr);
        return a;
    }

    @Transactional
    public Asistencia registrarManual(Integer idInscripcion, LocalDateTime fechaHora, Boolean asistio, boolean libre) {
        Inscripcion ins = idInscripcion == null ? null : inscripcionService.buscarPorId(idInscripcion);
        if (ins == null) throw new IllegalStateException("Selecciona una inscripción válida");
        // El organizador siempre registra con la fecha y hora de este momento
        LocalDateTime cuando = (libre && fechaHora != null) ? fechaHora : LocalDateTime.now();
        return registrar(ins, cuando, asistio != null ? asistio : false, MetodoValidacion.MANUAL, libre);
    }

    @Transactional
    public Asistencia editar(Integer idAsistencia, LocalDateTime fechaHora, Boolean asistio) {
        Asistencia a = buscarPorId(idAsistencia);
        if (a == null) throw new IllegalStateException("La asistencia no existe");
        if (fechaHora == null) throw new IllegalStateException("Escribe la fecha y hora");
        LocalDate dia = fechaHora.toLocalDate();
        if (!agendaService.eventoTieneAgendaEl(a.getEvento().getIdEvento(), dia)) {
            throw new IllegalStateException("El evento \"" + a.getEvento().getTitulo() + "\" no tiene agenda el " + dia.format(FECHA));
        }
        // Si se cambió de día, que no choque con otra asistencia de ese día
        if (!dia.equals(a.getFechaHoraEntrada().toLocalDate()) && asistenciaRepo.existsByInscripcion_IdInscripcionAndFechaHoraEntradaBetween(
                a.getInscripcion().getIdInscripcion(), inicioDelDia(dia), finDelDia(dia))) {
            throw new IllegalStateException("Ya hay una asistencia registrada el " + dia.format(FECHA));
        }
        a.setFechaHoraEntrada(fechaHora);
        a.setAsistio(asistio != null ? asistio : false);
        return asistenciaRepo.save(a);
    }

    // Borrado lógico: deleteById ejecuta el UPDATE ... SET estatus = 0 de @SQLDelete
    public void eliminar(Integer id) { asistenciaRepo.deleteById(id); }

    public boolean existePorEvento(Integer idEvento) { return asistenciaRepo.existsByEvento_IdEvento(idEvento); }

    public boolean existePorInscripcion(Integer idInscripcion) {
        return asistenciaRepo.existsByInscripcion_IdInscripcion(idInscripcion);
    }

    // Validaciones comunes a QR y MANUAL, y guardado de la asistencia
    private Asistencia registrar(Inscripcion ins, LocalDateTime fechaHora, boolean asistio, MetodoValidacion metodo,
                                 boolean libre) {
        LocalDate dia = fechaHora.toLocalDate();
        // a) Solo los INSCRITO pueden entrar (no los cancelados ni los de lista de espera)
        if (ins.getEstado() != EstadoInscripcion.INSCRITO) {
            throw new IllegalStateException(ins.getUsuario().getNombreCompleto() + " no está inscrito (estado: "
                    + ins.getEstado() + ")");
        }
        // b) El evento debe tener agenda ese día
        List<Agenda> agendasDelDia = agendaService.buscarPorEventoYDia(ins.getEvento().getIdEvento(), dia);
        if (agendasDelDia.isEmpty()) {
            throw new IllegalStateException("El evento \"" + ins.getEvento().getTitulo()
                    + "\" no tiene agenda el " + dia.format(FECHA));
        }
        // b.1) Si no es el ADMINISTRADOR: solo hoy, desde 30 min antes de empezar y hasta que termina el evento
        if (!libre) validarHorario(ins, agendasDelDia, fechaHora);
        // c) Una sola asistencia por día
        if (asistenciaRepo.existsByInscripcion_IdInscripcionAndFechaHoraEntradaBetween(
                ins.getIdInscripcion(), inicioDelDia(dia), finDelDia(dia))) {
            throw new IllegalStateException("La asistencia de " + ins.getUsuario().getNombreCompleto()
                    + " del " + dia.format(FECHA) + " ya estaba registrada");
        }
        // d) Si había una asistencia ELIMINADA (estatus 0) ese día, se reactiva en vez de crear otra
        Asistencia a = asistenciaRepo.buscarInactivaDelDia(ins.getIdInscripcion(), inicioDelDia(dia), finDelDia(dia));
        if (a == null) a = new Asistencia();
        a.setEstatus(1);
        a.setInscripcion(ins);
        a.setEvento(ins.getEvento());
        a.setUsuario(ins.getUsuario());
        a.setFechaHoraEntrada(fechaHora);
        a.setMetodoValidacion(metodo);
        a.setAsistio(asistio);
        return asistenciaRepo.save(a);
    }

    /*
     * Reglas del horario de asistencia (ORGANIZADOR y lectura de QR):
     *  - Solo se pasa asistencia del día de hoy.
     *  - Se activa 30 minutos antes de la hora de inicio.
     *  - Se cierra al terminar la hora del evento.
     */
    private void validarHorario(Inscripcion ins, List<Agenda> agendasDelDia, LocalDateTime ahora) {
        if (!ahora.toLocalDate().equals(LocalDate.now())) {
            throw new IllegalStateException("Solo se puede pasar asistencia del día de hoy");
        }
        LocalTime hora = ahora.toLocalTime();
        Agenda siguiente = null;
        Agenda ultima = null;
        for (Agenda a : agendasDelDia) {
            LocalTime abre = a.getHoraInicio().minusMinutes(MINUTOS_ANTES);
            if (!hora.isBefore(abre) && !hora.isAfter(a.getHoraFin())) return; // está dentro del horario
            if (hora.isBefore(abre) && (siguiente == null || a.getHoraInicio().isBefore(siguiente.getHoraInicio()))) siguiente = a;
            if (hora.isAfter(a.getHoraFin()) && (ultima == null || a.getHoraFin().isAfter(ultima.getHoraFin()))) ultima = a;
        }
        if (siguiente != null) {
            throw new IllegalStateException("Todavía no se puede pasar asistencia de \"" + ins.getEvento().getTitulo()
                    + "\": se activa a las " + siguiente.getHoraInicio().minusMinutes(MINUTOS_ANTES).format(HORA)
                    + " (30 minutos antes de empezar)");
        }
        throw new IllegalStateException("La asistencia de \"" + ins.getEvento().getTitulo() + "\" ya se cerró: el evento terminó a las "
                + ultima.getHoraFin().format(HORA));
    }

    private LocalDateTime inicioDelDia(LocalDate dia) { return dia.atStartOfDay(); }

    private LocalDateTime finDelDia(LocalDate dia) { return dia.atTime(LocalTime.MAX); }
}
