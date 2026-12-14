package itch.tspw.model;

import java.time.LocalDate;
import java.time.LocalDateTime;
import org.hibernate.annotations.SQLDelete;
import org.hibernate.annotations.SQLRestriction;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;

/*
 * Resultado de una consulta del pronóstico del clima para un evento.
 * Los datos vienen de la API externa Open-Meteo (gratuita, no necesita llave).
 */
/*
 * Borrado lógico (estatus 1 = activo, 0 = inactivo):
 *  - @SQLDelete: al eliminar NO se borra el registro, solo se cambia su estatus a 0.
 *  - @SQLRestriction: todas las consultas traen solo los registros con estatus = 1.
 */
@SQLDelete(sql = "UPDATE climas SET estatus = 0 WHERE id_clima = ?")
@SQLRestriction("estatus = 1")
@Entity
@Table(name = "climas")
public class Clima {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer idClima;

    // Evento al que corresponde el pronóstico
    @ManyToOne
    @JoinColumn(name = "idEvento")
    private Evento evento;

    @Column(length = 100)
    private String ciudad;              // Ej. Chilpancingo

    private Double latitud;
    private Double longitud;

    private LocalDate fechaPronostico;  // Día del evento que se consultó

    private Double temperatura;         // Temperatura máxima del día (°C)
    private Double temperaturaMinima;   // Temperatura mínima del día (°C)
    private Integer probabilidadLluvia; // Probabilidad máxima de lluvia del día (%)
    private Integer codigoClima;        // Código WMO que regresa la API (0 = despejado, 61 = lluvia...)

    @Column(length = 60)
    private String condicionClimatica;  // Descripción en español del código (Ej. "Lluvia moderada")

    private Double velocidadViento;     // Viento máximo del día (km/h)

    private LocalDateTime fechaConsulta; // Cuándo se consultó la API

    private Boolean alertaRiesgo = false; // true = "Evento en riesgo por condiciones meteorológicas"

    @Column(length = 255)
    private String motivoRiesgo;        // Explica por qué hay (o no hay) riesgo

    // Qué decidió el organizador (PENDIENTE mientras no decida)
    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private DecisionClima decision = DecisionClima.NO_APLICA;

    private LocalDateTime fechaDecision;

    // 1 = activo, 0 = inactivo (eliminado). Se maneja solo al eliminar o reactivar
    private Integer estatus = 1;

    /*
     * Ícono de Bootstrap Icons según el código del clima.
     * @Transient = no se guarda en la base, se calcula al mostrarlo.
     */
    @Transient
    public String getIcono() {
        if (codigoClima == null) return "bi-question-circle";
        int c = codigoClima;
        if (c == 0) return "bi-sun";
        if (c <= 2) return "bi-cloud-sun";
        if (c == 3) return "bi-cloud";
        if (c == 45 || c == 48) return "bi-cloud-fog";
        if (c >= 51 && c <= 57) return "bi-cloud-drizzle";
        if (c == 65 || c == 82) return "bi-cloud-rain-heavy";
        if ((c >= 61 && c <= 67) || (c >= 80 && c <= 81)) return "bi-cloud-rain";
        if ((c >= 71 && c <= 77) || c == 85 || c == 86) return "bi-snow";
        if (c >= 95) return "bi-cloud-lightning-rain";
        return "bi-cloud";
    }

    // Getters y setters
    public Integer getIdClima() { return idClima; }
    public void setIdClima(Integer idClima) { this.idClima = idClima; }
    public Evento getEvento() { return evento; }
    public void setEvento(Evento evento) { this.evento = evento; }
    public String getCiudad() { return ciudad; }
    public void setCiudad(String ciudad) { this.ciudad = ciudad; }
    public Double getLatitud() { return latitud; }
    public void setLatitud(Double latitud) { this.latitud = latitud; }
    public Double getLongitud() { return longitud; }
    public void setLongitud(Double longitud) { this.longitud = longitud; }
    public LocalDate getFechaPronostico() { return fechaPronostico; }
    public void setFechaPronostico(LocalDate fechaPronostico) { this.fechaPronostico = fechaPronostico; }
    public Double getTemperatura() { return temperatura; }
    public void setTemperatura(Double temperatura) { this.temperatura = temperatura; }
    public Double getTemperaturaMinima() { return temperaturaMinima; }
    public void setTemperaturaMinima(Double temperaturaMinima) { this.temperaturaMinima = temperaturaMinima; }
    public Integer getProbabilidadLluvia() { return probabilidadLluvia; }
    public void setProbabilidadLluvia(Integer probabilidadLluvia) { this.probabilidadLluvia = probabilidadLluvia; }
    public Integer getCodigoClima() { return codigoClima; }
    public void setCodigoClima(Integer codigoClima) { this.codigoClima = codigoClima; }
    public String getCondicionClimatica() { return condicionClimatica; }
    public void setCondicionClimatica(String condicionClimatica) { this.condicionClimatica = condicionClimatica; }
    public Double getVelocidadViento() { return velocidadViento; }
    public void setVelocidadViento(Double velocidadViento) { this.velocidadViento = velocidadViento; }
    public LocalDateTime getFechaConsulta() { return fechaConsulta; }
    public void setFechaConsulta(LocalDateTime fechaConsulta) { this.fechaConsulta = fechaConsulta; }
    public Boolean getAlertaRiesgo() { return alertaRiesgo; }
    public void setAlertaRiesgo(Boolean alertaRiesgo) { this.alertaRiesgo = alertaRiesgo; }
    public String getMotivoRiesgo() { return motivoRiesgo; }
    public void setMotivoRiesgo(String motivoRiesgo) { this.motivoRiesgo = motivoRiesgo; }
    public DecisionClima getDecision() { return decision; }
    public void setDecision(DecisionClima decision) { this.decision = decision; }
    public LocalDateTime getFechaDecision() { return fechaDecision; }
    public void setFechaDecision(LocalDateTime fechaDecision) { this.fechaDecision = fechaDecision; }

    public Integer getEstatus() { return estatus; }
    public void setEstatus(Integer estatus) { this.estatus = estatus; }

    @Override
    public String toString() {
        return "Clima [idClima=" + idClima + ", fechaPronostico=" + fechaPronostico + ", temperatura=" + temperatura
                + ", probabilidadLluvia=" + probabilidadLluvia + ", alertaRiesgo=" + alertaRiesgo + "]";
    }
}
