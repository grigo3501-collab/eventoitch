package itch.tspw.model;

import java.time.LocalDate;
import org.hibernate.annotations.SQLDelete;
import org.hibernate.annotations.SQLRestriction;
import org.springframework.format.annotation.DateTimeFormat;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/*
 * Sábado o domingo que el ADMINISTRADOR habilita como excepción
 * para que se puedan agendar eventos ese día.
 */
/*
 * Borrado lógico (estatus 1 = activo, 0 = inactivo):
 *  - @SQLDelete: al eliminar NO se borra el registro, solo se cambia su estatus a 0.
 *  - @SQLRestriction: todas las consultas traen solo los registros con estatus = 1.
 */
@SQLDelete(sql = "UPDATE dias_excepcion SET estatus = 0 WHERE id_dia_excepcion = ?")
@SQLRestriction("estatus = 1")
@Entity
@Table(name = "dias_excepcion")
public class DiaExcepcion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer idDiaExcepcion;

    @DateTimeFormat(pattern = "yyyy-MM-dd")
    @Column(nullable = false, unique = true)
    private LocalDate fecha;

    @Column(length = 150)
    private String motivo;          // Ej. "Feria de ciencias en sábado"

    // 1 = activo, 0 = inactivo (eliminado). Se maneja solo al eliminar o reactivar
    private Integer estatus = 1;

    // Getters y setters
    public Integer getIdDiaExcepcion() { return idDiaExcepcion; }
    public void setIdDiaExcepcion(Integer idDiaExcepcion) { this.idDiaExcepcion = idDiaExcepcion; }
    public LocalDate getFecha() { return fecha; }
    public void setFecha(LocalDate fecha) { this.fecha = fecha; }
    public String getMotivo() { return motivo; }
    public void setMotivo(String motivo) { this.motivo = motivo; }
    public Integer getEstatus() { return estatus; }
    public void setEstatus(Integer estatus) { this.estatus = estatus; }

    @Override
    public String toString() {
        return "DiaExcepcion [idDiaExcepcion=" + idDiaExcepcion + ", fecha=" + fecha + "]";
    }
}
