package itch.tspw.model;

import java.time.LocalDateTime;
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

@Entity
@Table(name = "inscripciones")
public class Inscripcion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer idInscripcion;

    // A qué evento se inscribe
    @ManyToOne
    @JoinColumn(name = "idEvento")
    private Evento evento;

    // Quién se inscribe (estudiante, docente o invitado)
    @ManyToOne
    @JoinColumn(name = "idUsuario")
    private Usuario usuario;

    // Fecha y hora en que se inscribió (sirve para el orden de la lista de espera)
    private LocalDateTime fechaInscripcion;

    @Enumerated(EnumType.STRING)
    @Column(length = 20, columnDefinition = "varchar(20)")
    private EstadoInscripcion estado;   // INSCRITO, CANCELADO, EN_LISTA_ESPERA, SOLICITADA o RECHAZADA

    // Getters y setters
    public Integer getIdInscripcion() { return idInscripcion; }
    public void setIdInscripcion(Integer idInscripcion) { this.idInscripcion = idInscripcion; }
    public Evento getEvento() { return evento; }
    public void setEvento(Evento evento) { this.evento = evento; }
    public Usuario getUsuario() { return usuario; }
    public void setUsuario(Usuario usuario) { this.usuario = usuario; }
    public LocalDateTime getFechaInscripcion() { return fechaInscripcion; }
    public void setFechaInscripcion(LocalDateTime fechaInscripcion) { this.fechaInscripcion = fechaInscripcion; }
    public EstadoInscripcion getEstado() { return estado; }
    public void setEstado(EstadoInscripcion estado) { this.estado = estado; }

    @Override
    public String toString() {
        return "Inscripcion [idInscripcion=" + idInscripcion + ", fechaInscripcion=" + fechaInscripcion + ", estado=" + estado + "]";
    }
}
