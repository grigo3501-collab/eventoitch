package itch.tspw.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import itch.tspw.dto.FilaReporteEvento;
import itch.tspw.dto.ResumenReporte;
import itch.tspw.model.Asistencia;
import itch.tspw.model.EstadoEvento;
import itch.tspw.model.Evento;
import itch.tspw.model.Inscripcion;
import itch.tspw.model.Reporte;
import itch.tspw.model.TipoReporte;
import itch.tspw.repository.ReporteRepository;

@Service
public class ReporteServiceJpa implements IReporteService {

    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    @Autowired
    private ReporteRepository reporteRepo;
    @Autowired
    private IEventoService eventoService;
    @Autowired
    private IInscripcionService inscripcionService;
    @Autowired
    private IAsistenciaService asistenciaService;
    @Autowired
    private IAgendaService agendaService;
    @Autowired
    private IConstanciaService constanciaService;
    @Autowired
    private IClimaService climaService;
    @Autowired
    private ICalendarioService calendarioService;

    public List<Reporte> buscarTodos() { return reporteRepo.findAllByOrderByFechaGeneracionDesc(); }

    public List<Reporte> buscarPorTipo(TipoReporte tipo) {
        return tipo == null ? buscarTodos() : reporteRepo.findByTipoReporteOrderByFechaGeneracionDesc(tipo);
    }

    public Reporte buscarPorId(Integer id) { return reporteRepo.findById(id).orElse(null); }

    public ResumenReporte calcular(TipoReporte tipo, Integer idEvento, LocalDate desde, LocalDate hasta) {
        if (tipo == null) throw new IllegalStateException("Selecciona el tipo de reporte");
        ResumenReporte r = new ResumenReporte();
        List<Evento> eventos = new ArrayList<>();

        if (tipo == TipoReporte.POR_EVENTO) {
            Evento e = (idEvento != null) ? eventoService.buscarPorId(idEvento) : null;
            if (e == null) throw new IllegalStateException("Selecciona el evento del reporte");
            eventos.add(e);
            r.setTitulo("Reporte del evento: " + e.getTitulo());
            r.setDescripcionFiltro("Evento: " + e.getTitulo());
        } else {
            if (desde != null && hasta != null && desde.isAfter(hasta)) {
                throw new IllegalStateException("La fecha 'desde' no puede ser posterior a la fecha 'hasta'");
            }
            eventos.addAll(eventoService.buscarTodos());
            r.setTitulo("Reporte general de eventos");
            r.setDescripcionFiltro(descripcionRango(desde, hasta));
        }

        // Para que la gráfica de estados salga en el mismo orden siempre
        for (EstadoEvento est : EstadoEvento.values()) r.getEventosPorEstado().put(est.name(), 0L);
        Map<String, ResumenReporte.FilaCategoria> categorias = new LinkedHashMap<>();

        for (Evento e : eventos) {
            List<LocalDate> dias = calendarioService.diasDelEvento(agendaService.buscarPorEvento(e.getIdEvento()));
            // En el reporte general con rango de fechas, solo entran los eventos con algún día en el rango
            if (tipo == TipoReporte.GENERAL && (desde != null || hasta != null)) {
                boolean entra = dias.stream().anyMatch(d -> (desde == null || !d.isBefore(desde)) && (hasta == null || !d.isAfter(hasta)));
                if (!entra) continue;
            }
            FilaReporteEvento fila = calcularEvento(e, dias);
            r.getEventos().add(fila);
            r.getEventosPorEstado().merge(fila.getEstado(), 1L, Long::sum);
            categorias.computeIfAbsent(fila.getCategoria(), n -> new ResumenReporte.FilaCategoria(n, fila.getColorCategoria())).sumar(fila);
        }
        // Quita los estados que no tienen eventos
        r.getEventosPorEstado().values().removeIf(v -> v == 0);
        r.getCategorias().addAll(categorias.values());
        return r;
    }

    // Métricas de un evento: inscripciones, asistencia por día, constancias y clima
    private FilaReporteEvento calcularEvento(Evento e, List<LocalDate> dias) {
        FilaReporteEvento f = new FilaReporteEvento();
        f.setIdEvento(e.getIdEvento());
        f.setTitulo(e.getTitulo());
        f.setCategoria(e.getCategoria() != null ? e.getCategoria().getNombre() : "Sin categoría");
        f.setColorCategoria(e.getCategoria() != null ? e.getCategoria().getColorIdentificador() : "#6c757d");
        f.setEstado(e.getEstado() != null ? e.getEstado().name() : EstadoEvento.PROGRAMADO.name());
        f.setEspacio(e.getEspacio() != null ? e.getEspacio().getNombre() : "-");
        f.setCupoMaximo(e.getCupoMaximo());
        f.setDiasEvento(dias.size());
        if (!dias.isEmpty()) {
            f.setPrimerDia(dias.get(0));
            f.setUltimoDia(dias.get(dias.size() - 1));
        }

        // Inscripciones por estado
        for (Inscripcion i : inscripcionService.buscarPorEvento(e.getIdEvento())) {
            if (i.getEstado() == null) continue;
            switch (i.getEstado()) {
                case INSCRITO -> f.setInscritos(f.getInscritos() + 1);
                case EN_LISTA_ESPERA -> f.setEnEspera(f.getEnEspera() + 1);
                case CANCELADO -> f.setCancelados(f.getCancelados() + 1);
            }
        }

        // Asistencias: solo las marcadas como "asistió" y en días del evento (lunes a viernes)
        Set<LocalDate> diasEvento = new HashSet<>(dias);
        Map<LocalDate, Set<Integer>> porDia = new HashMap<>();
        Set<Integer> unicos = new HashSet<>();
        for (Asistencia a : asistenciaService.buscar(e.getIdEvento(), null)) {
            if (!Boolean.TRUE.equals(a.getAsistio()) || a.getFechaHoraEntrada() == null || a.getUsuario() == null) continue;
            LocalDate dia = a.getFechaHoraEntrada().toLocalDate();
            if (!diasEvento.contains(dia)) continue;
            Integer idEst = a.getUsuario().getIdUsuario();
            if (porDia.computeIfAbsent(dia, d -> new HashSet<>()).add(idEst)) {
                f.setAsistencias(f.getAsistencias() + 1);
            }
            unicos.add(idEst);
        }
        f.setAsistentesUnicos(unicos.size());
        for (LocalDate d : dias) {
            f.getAsistenciaPorDia().add(new FilaReporteEvento.DiaAsistencia(d, porDia.getOrDefault(d, Set.of()).size(), f.getInscritos()));
        }

        f.setConstancias(constanciaService.contarPorEvento(e.getIdEvento()));
        f.setEnRiesgoClima(!climaService.buscar(e.getIdEvento(), true).isEmpty());
        return f;
    }

    public Reporte generar(TipoReporte tipo, Integer idEvento, LocalDate desde, LocalDate hasta) {
        ResumenReporte resumen = calcular(tipo, idEvento, desde, hasta);
        Reporte rep = new Reporte();
        rep.setTipoReporte(tipo);
        rep.setFechaGeneracion(LocalDateTime.now());
        // Ej. "idEvento=3" o "desde=2026-11-01;hasta=2026-11-30"
        List<String> params = new ArrayList<>();
        if (tipo == TipoReporte.POR_EVENTO) params.add("idEvento=" + idEvento);
        if (tipo == TipoReporte.GENERAL && desde != null) params.add("desde=" + desde);
        if (tipo == TipoReporte.GENERAL && hasta != null) params.add("hasta=" + hasta);
        rep.setParametrosFiltro(String.join(";", params));
        String texto = resumen.getTitulo() + " (" + resumen.getDescripcionFiltro() + ") | " + resumen.getTextoResumen();
        rep.setDatosResumen(texto.length() > 1000 ? texto.substring(0, 1000) : texto);
        return reporteRepo.save(rep);
    }

    public ResumenReporte resumenDe(Reporte reporte) {
        Map<String, String> p = leerParametros(reporte.getParametrosFiltro());
        Integer idEvento = p.containsKey("idEvento") ? Integer.valueOf(p.get("idEvento")) : null;
        LocalDate desde = p.containsKey("desde") ? LocalDate.parse(p.get("desde")) : null;
        LocalDate hasta = p.containsKey("hasta") ? LocalDate.parse(p.get("hasta")) : null;
        return calcular(reporte.getTipoReporte(), idEvento, desde, hasta);
    }

    public void eliminar(Integer id) { reporteRepo.deleteById(id); }

    // "k=v;k=v" -> mapa
    private Map<String, String> leerParametros(String texto) {
        Map<String, String> m = new HashMap<>();
        if (texto == null || texto.isBlank()) return m;
        for (String par : texto.split(";")) {
            String[] kv = par.split("=", 2);
            if (kv.length == 2 && !kv[1].isBlank() && !kv[1].equals("null")) m.put(kv[0].trim(), kv[1].trim());
        }
        return m;
    }

    private String descripcionRango(LocalDate desde, LocalDate hasta) {
        if (desde == null && hasta == null) return "Todos los eventos";
        if (desde == null) return "Eventos hasta el " + hasta.format(FECHA);
        if (hasta == null) return "Eventos desde el " + desde.format(FECHA);
        return "Eventos del " + desde.format(FECHA) + " al " + hasta.format(FECHA);
    }
}
