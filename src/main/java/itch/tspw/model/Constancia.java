package itch.tspw.model;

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

/*
 * Constancia de asistencia a un evento.
 * El PDF NO se guarda en disco: se genera al momento (dinámicamente) con los datos
 * de la base cada vez que se abre la dirección urlDocumentoPDF.
 */
/*
 * Borrado lógico (estatus 1 = activo, 0 = inactivo):
 *  - @SQLDelete: al eliminar NO se borra el registro, solo se cambia su estatus a 0.
 *  - @SQLRestriction: todas las consultas traen solo los registros con estatus = 1.
 */
@SQLDelete(sql = "UPDATE constancias SET estatus = 0 WHERE id_constancia = ?")
@SQLRestriction("estatus = 1")
@Entity
@Table(name = "constancias")
public class Constancia {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer idConstancia;

    @ManyToOne
    @JoinColumn(name = "idUsuario")
    private Usuario usuario;

    @ManyToOne
    @JoinColumn(name = "idEvento")
    private Evento evento;

    // Inscripción de la que sale la constancia (una constancia por inscripción)
    @ManyToOne
    @JoinColumn(name = "idInscripcion")
    private Inscripcion inscripcion;

    @Column(nullable = false, unique = true, length = 30)
    private String folioUnico;          // Ej. ITCH-2026-0003-00012

    private LocalDateTime fechaEmision;

    @Column(length = 150)
    private String urlDocumentoPDF;     // Ej. /constancia/pdf/ITCH-2026-0003-00012

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private PlantillaConstancia plantillaUsada = PlantillaConstancia.CLASICA;

    private Integer diasAsistidos;      // Días que asistió el estudiante
    private Integer diasEvento;         // Días que duró el evento

    // 1 = activo, 0 = inactivo (eliminado). Se maneja solo al eliminar o reactivar
    private Integer estatus = 1;

    // Getters y setters
    public Integer getIdConstancia() { return idConstancia; }
    public void setIdConstancia(Integer idConstancia) { this.idConstancia = idConstancia; }
    public Usuario getUsuario() { return usuario; }
    public void setUsuario(Usuario usuario) { this.usuario = usuario; }
    public Evento getEvento() { return evento; }
    public void setEvento(Evento evento) { this.evento = evento; }
    public Inscripcion getInscripcion() { return inscripcion; }
    public void setInscripcion(Inscripcion inscripcion) { this.inscripcion = inscripcion; }
    public String getFolioUnico() { return folioUnico; }
    public void setFolioUnico(String folioUnico) { this.folioUnico = folioUnico; }
    public LocalDateTime getFechaEmision() { return fechaEmision; }
    public void setFechaEmision(LocalDateTime fechaEmision) { this.fechaEmision = fechaEmision; }
    public String getUrlDocumentoPDF() { return urlDocumentoPDF; }
    public void setUrlDocumentoPDF(String urlDocumentoPDF) { this.urlDocumentoPDF = urlDocumentoPDF; }
    public PlantillaConstancia getPlantillaUsada() { return plantillaUsada; }
    public void setPlantillaUsada(PlantillaConstancia plantillaUsada) { this.plantillaUsada = plantillaUsada; }
    public Integer getDiasAsistidos() { return diasAsistidos; }
    public void setDiasAsistidos(Integer diasAsistidos) { this.diasAsistidos = diasAsistidos; }
    public Integer getDiasEvento() { return diasEvento; }
    public void setDiasEvento(Integer diasEvento) { this.diasEvento = diasEvento; }

    public Integer getEstatus() { return estatus; }
    public void setEstatus(Integer estatus) { this.estatus = estatus; }

    @Override
    public String toString() {
        return "Constancia [idConstancia=" + idConstancia + ", folioUnico=" + folioUnico + ", fechaEmision=" + fechaEmision + "]";
    }
}
