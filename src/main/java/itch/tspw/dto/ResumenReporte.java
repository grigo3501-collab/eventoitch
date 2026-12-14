package itch.tspw.dto;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// Todos los números de un reporte (globales + uno por evento)
public class ResumenReporte {
    private String titulo;
    private String descripcionFiltro;
    private List<FilaReporteEvento> eventos = new ArrayList<>();
    private Map<String, Long> eventosPorEstado = new LinkedHashMap<>();
    private List<FilaCategoria> categorias = new ArrayList<>();

    // ----- Totales (se calculan sumando los eventos) -----
    public int getTotalEventos() { return eventos.size(); }
    public long getTotalInscritos() { return eventos.stream().mapToLong(FilaReporteEvento::getInscritos).sum(); }
    public long getTotalEnEspera() { return eventos.stream().mapToLong(FilaReporteEvento::getEnEspera).sum(); }
    public long getTotalCancelados() { return eventos.stream().mapToLong(FilaReporteEvento::getCancelados).sum(); }
    public long getTotalAsistencias() { return eventos.stream().mapToLong(FilaReporteEvento::getAsistencias).sum(); }
    public long getTotalAsistentesUnicos() { return eventos.stream().mapToLong(FilaReporteEvento::getAsistentesUnicos).sum(); }
    public long getTotalConstancias() { return eventos.stream().mapToLong(FilaReporteEvento::getConstancias).sum(); }
    public long getEventosEnRiesgo() { return eventos.stream().filter(FilaReporteEvento::isEnRiesgoClima).count(); }

    // % de asistencia global = todas las asistencias / todas las esperadas (inscritos x días)
    public Integer getPorcentajeAsistenciaGlobal() {
        long esperadas = eventos.stream().mapToLong(e -> e.getInscritos() * e.getDiasEvento()).sum();
        return esperadas == 0 ? null : Math.round(getTotalAsistencias() * 100f / esperadas);
    }

    // Promedio de ocupación de los eventos que tienen cupo máximo
    public Integer getPorcentajeOcupacionPromedio() {
        return (int) Math.round(eventos.stream().filter(e -> e.getPorcentajeOcupacion() != null)
                .mapToInt(FilaReporteEvento::getPorcentajeOcupacion).average().orElse(-1));
    }

    // Texto corto que se guarda en Reporte.datosResumen
    public String getTextoResumen() {
        Integer asis = getPorcentajeAsistenciaGlobal();
        return "Eventos: " + getTotalEventos() + " | Inscritos: " + getTotalInscritos() + " | En espera: " + getTotalEnEspera()
                + " | Cancelados: " + getTotalCancelados() + " | Asistencias: " + getTotalAsistencias()
                + " | Asistencia global: " + (asis == null ? "sin datos" : asis + "%")
                + " | Constancias: " + getTotalConstancias() + " | Eventos en riesgo por clima: " + getEventosEnRiesgo();
    }

    // Totales por categoría
    public static class FilaCategoria {
        private String nombre;
        private String color;
        private long eventos;
        private long inscritos;
        private long asistencias;
        public FilaCategoria(String nombre, String color) { this.nombre = nombre; this.color = color; }
        public void sumar(FilaReporteEvento e) { eventos++; inscritos += e.getInscritos(); asistencias += e.getAsistencias(); }
        public String getNombre() { return nombre; }
        public String getColor() { return color; }
        public long getEventos() { return eventos; }
        public long getInscritos() { return inscritos; }
        public long getAsistencias() { return asistencias; }
    }

    // Getters y setters
    public String getTitulo() { return titulo; }
    public void setTitulo(String titulo) { this.titulo = titulo; }
    public String getDescripcionFiltro() { return descripcionFiltro; }
    public void setDescripcionFiltro(String descripcionFiltro) { this.descripcionFiltro = descripcionFiltro; }
    public List<FilaReporteEvento> getEventos() { return eventos; }
    public Map<String, Long> getEventosPorEstado() { return eventosPorEstado; }
    public List<FilaCategoria> getCategorias() { return categorias; }
}
