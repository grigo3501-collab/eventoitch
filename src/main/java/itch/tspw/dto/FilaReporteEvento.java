package itch.tspw.dto;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

// Métricas de un evento dentro de un reporte
public class FilaReporteEvento {
    private Integer idEvento;
    private String titulo;
    private String categoria;
    private String colorCategoria;
    private String estado;
    private String espacio;
    private Integer cupoMaximo;
    private long inscritos;
    private long enEspera;
    private long cancelados;
    private int diasEvento;
    private long asistencias;        // asistencias registradas como "asistió"
    private long asistentesUnicos;   // estudiantes distintos que asistieron al menos un día
    private long constancias;
    private boolean enRiesgoClima;   // alguna consulta del clima marcó riesgo
    private LocalDate primerDia;
    private LocalDate ultimoDia;
    private List<DiaAsistencia> asistenciaPorDia = new ArrayList<>();

    // % de asistencia = asistencias / (inscritos x días). null si no hay datos
    public Integer getPorcentajeAsistencia() {
        long esperadas = inscritos * diasEvento;
        return esperadas == 0 ? null : Math.round(asistencias * 100f / esperadas);
    }

    // % de ocupación = inscritos / cupo. null si no tiene cupo máximo
    public Integer getPorcentajeOcupacion() {
        return (cupoMaximo == null || cupoMaximo == 0) ? null : Math.round(inscritos * 100f / cupoMaximo);
    }

    // Asistentes de un día del evento
    public static class DiaAsistencia {
        private LocalDate fecha;
        private long asistentes;
        private int porcentaje;
        public DiaAsistencia(LocalDate fecha, long asistentes, long inscritos) {
            this.fecha = fecha;
            this.asistentes = asistentes;
            this.porcentaje = inscritos == 0 ? 0 : Math.round(asistentes * 100f / inscritos);
        }
        public LocalDate getFecha() { return fecha; }
        public long getAsistentes() { return asistentes; }
        public int getPorcentaje() { return porcentaje; }
        // Ej. "lun 16/11/2026" (siempre en español, sin importar el idioma del navegador)
        public String getDiaTexto() {
            return fecha.format(java.time.format.DateTimeFormatter.ofPattern("EEE dd/MM/yyyy", java.util.Locale.forLanguageTag("es-MX")));
        }
    }

    // Getters y setters
    public Integer getIdEvento() { return idEvento; }
    public void setIdEvento(Integer idEvento) { this.idEvento = idEvento; }
    public String getTitulo() { return titulo; }
    public void setTitulo(String titulo) { this.titulo = titulo; }
    public String getCategoria() { return categoria; }
    public void setCategoria(String categoria) { this.categoria = categoria; }
    public String getColorCategoria() { return colorCategoria; }
    public void setColorCategoria(String colorCategoria) { this.colorCategoria = colorCategoria; }
    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }
    public String getEspacio() { return espacio; }
    public void setEspacio(String espacio) { this.espacio = espacio; }
    public Integer getCupoMaximo() { return cupoMaximo; }
    public void setCupoMaximo(Integer cupoMaximo) { this.cupoMaximo = cupoMaximo; }
    public long getInscritos() { return inscritos; }
    public void setInscritos(long inscritos) { this.inscritos = inscritos; }
    public long getEnEspera() { return enEspera; }
    public void setEnEspera(long enEspera) { this.enEspera = enEspera; }
    public long getCancelados() { return cancelados; }
    public void setCancelados(long cancelados) { this.cancelados = cancelados; }
    public int getDiasEvento() { return diasEvento; }
    public void setDiasEvento(int diasEvento) { this.diasEvento = diasEvento; }
    public long getAsistencias() { return asistencias; }
    public void setAsistencias(long asistencias) { this.asistencias = asistencias; }
    public long getAsistentesUnicos() { return asistentesUnicos; }
    public void setAsistentesUnicos(long asistentesUnicos) { this.asistentesUnicos = asistentesUnicos; }
    public long getConstancias() { return constancias; }
    public void setConstancias(long constancias) { this.constancias = constancias; }
    public boolean isEnRiesgoClima() { return enRiesgoClima; }
    public void setEnRiesgoClima(boolean enRiesgoClima) { this.enRiesgoClima = enRiesgoClima; }
    public LocalDate getPrimerDia() { return primerDia; }
    public void setPrimerDia(LocalDate primerDia) { this.primerDia = primerDia; }
    public LocalDate getUltimoDia() { return ultimoDia; }
    public void setUltimoDia(LocalDate ultimoDia) { this.ultimoDia = ultimoDia; }
    public List<DiaAsistencia> getAsistenciaPorDia() { return asistenciaPorDia; }
    public void setAsistenciaPorDia(List<DiaAsistencia> asistenciaPorDia) { this.asistenciaPorDia = asistenciaPorDia; }
}
