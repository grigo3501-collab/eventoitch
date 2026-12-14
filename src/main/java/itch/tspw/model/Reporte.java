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
import jakarta.persistence.Table;

/*
 * Registro de cada reporte generado: qué tipo, con qué filtros, cuándo y un resumen de los datos.
 * Las tablas y gráficas del reporte se calculan al momento con los datos actuales.
 */
/*
 * Borrado lógico (estatus 1 = activo, 0 = inactivo):
 *  - @SQLDelete: al eliminar NO se borra el registro, solo se cambia su estatus a 0.
 *  - @SQLRestriction: todas las consultas traen solo los registros con estatus = 1.
 */
@SQLDelete(sql = "UPDATE reportes SET estatus = 0 WHERE id_reporte = ?")
@SQLRestriction("estatus = 1")
@Entity
@Table(name = "reportes")
public class Reporte {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer idReporte;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private TipoReporte tipoReporte;

    // Filtros usados, en formato clave=valor separados por ";" (Ej. "idEvento=3" o "desde=2026-11-01;hasta=2026-11-30")
    @Column(length = 255)
    private String parametrosFiltro;

    private LocalDateTime fechaGeneracion;

    // Resumen de los números al momento de generarlo
    @Column(length = 1000)
    private String datosResumen;

    // 1 = activo, 0 = inactivo (eliminado). Se maneja solo al eliminar o reactivar
    private Integer estatus = 1;

    // Getters y setters
    public Integer getIdReporte() { return idReporte; }
    public void setIdReporte(Integer idReporte) { this.idReporte = idReporte; }
    public TipoReporte getTipoReporte() { return tipoReporte; }
    public void setTipoReporte(TipoReporte tipoReporte) { this.tipoReporte = tipoReporte; }
    public String getParametrosFiltro() { return parametrosFiltro; }
    public void setParametrosFiltro(String parametrosFiltro) { this.parametrosFiltro = parametrosFiltro; }
    public LocalDateTime getFechaGeneracion() { return fechaGeneracion; }
    public void setFechaGeneracion(LocalDateTime fechaGeneracion) { this.fechaGeneracion = fechaGeneracion; }
    public String getDatosResumen() { return datosResumen; }
    public void setDatosResumen(String datosResumen) { this.datosResumen = datosResumen; }

    public Integer getEstatus() { return estatus; }
    public void setEstatus(Integer estatus) { this.estatus = estatus; }

    @Override
    public String toString() {
        return "Reporte [idReporte=" + idReporte + ", tipoReporte=" + tipoReporte + ", fechaGeneracion=" + fechaGeneracion + "]";
    }
}
