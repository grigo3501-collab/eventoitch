package itch.tspw.model;

import java.time.LocalDateTime;
import org.springframework.format.annotation.DateTimeFormat;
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
 * Una asistencia por inscripción y por día.
 * Si el evento dura del 9 al 12, el participante puede tener hasta 4 registros.
 */
/*
 * Borrado lógico (estatus 1 = activo, 0 = inactivo):
 *  - @SQLDelete: al eliminar NO se borra el registro, solo se cambia su estatus a 0.
 *  - @SQLRestriction: todas las consultas traen solo los registros con estatus = 1.
 */
@SQLDelete(sql = "UPDATE asistencias SET estatus = 0 WHERE id_asistencia = ?")
@SQLRestriction("estatus = 1")
@Entity
@Table(name = "asistencias")
public class Asistencia {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer idAsistencia;

    @ManyToOne
    @JoinColumn(name = "idInscripcion")
    private Inscripcion inscripcion;

    // Se guardan también el evento y el usuario para buscar más fácil
    @ManyToOne
    @JoinColumn(name = "idEvento")
    private Evento evento;

    @ManyToOne
    @JoinColumn(name = "idUsuario")
    private Usuario usuario;

    // Formato del campo datetime-local del formulario
    @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm")
    private LocalDateTime fechaHoraEntrada;

    @Enumerated(EnumType.STRING)
    @Column(length = 10)
    private MetodoValidacion metodoValidacion;  // QR o MANUAL

    private Boolean asistio = true;              // false = se registró como falta

    // 1 = activo, 0 = inactivo (eliminado). Se maneja solo al eliminar o reactivar
    private Integer estatus = 1;

    // Getters y setters
    public Integer getIdAsistencia() { return idAsistencia; }
    public void setIdAsistencia(Integer idAsistencia) { this.idAsistencia = idAsistencia; }
    public Inscripcion getInscripcion() { return inscripcion; }
    public void setInscripcion(Inscripcion inscripcion) { this.inscripcion = inscripcion; }
    public Evento getEvento() { return evento; }
    public void setEvento(Evento evento) { this.evento = evento; }
    public Usuario getUsuario() { return usuario; }
    public void setUsuario(Usuario usuario) { this.usuario = usuario; }
    public LocalDateTime getFechaHoraEntrada() { return fechaHoraEntrada; }
    public void setFechaHoraEntrada(LocalDateTime fechaHoraEntrada) { this.fechaHoraEntrada = fechaHoraEntrada; }
    public MetodoValidacion getMetodoValidacion() { return metodoValidacion; }
    public void setMetodoValidacion(MetodoValidacion metodoValidacion) { this.metodoValidacion = metodoValidacion; }
    public Boolean getAsistio() { return asistio; }
    public void setAsistio(Boolean asistio) { this.asistio = asistio; }

    public Integer getEstatus() { return estatus; }
    public void setEstatus(Integer estatus) { this.estatus = estatus; }

    @Override
    public String toString() {
        return "Asistencia [idAsistencia=" + idAsistencia + ", fechaHoraEntrada=" + fechaHoraEntrada
                + ", metodoValidacion=" + metodoValidacion + ", asistio=" + asistio + "]";
    }
}
