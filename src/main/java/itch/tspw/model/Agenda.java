package itch.tspw.model;

import java.time.LocalDate;
import java.time.LocalTime;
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
 * Borrado lógico (estatus 1 = activo, 0 = inactivo):
 *  - @SQLDelete: al eliminar NO se borra el registro, solo se cambia su estatus a 0.
 *  - @SQLRestriction: todas las consultas traen solo los registros con estatus = 1.
 */
@SQLDelete(sql = "UPDATE agendas SET estatus = 0 WHERE id_agenda = ?")
@SQLRestriction("estatus = 1")
@Entity
@Table(name = "agendas") // crea la tabla agendas con FK a eventos y espacios
public class Agenda {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer idAgenda;

    // Primer día del evento; el formato coincide con el campo de fecha del formulario
    @Column(nullable = false)
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private LocalDate fechaInicio;

    // Último día del evento (igual a fechaInicio si dura un solo día)
    @Column(nullable = false)
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private LocalDate fechaFin;

    // Horario de cada día, en formato 24 h (se repite del día de inicio al día de fin)
    @Column(nullable = false)
    @DateTimeFormat(pattern = "HH:mm")
    private LocalTime horaInicio;

    @Column(nullable = false)
    @DateTimeFormat(pattern = "HH:mm")
    private LocalTime horaFin;

    // Qué evento se agenda
    @ManyToOne
    @JoinColumn(name = "idEvento")
    private Evento evento;

    // Dónde se hace en esas fechas
    @ManyToOne
    @JoinColumn(name = "idEspacio")
    private Espacio espacio;

    // RESERVADO, CONFIRMADO o CANCELADO (las canceladas liberan el espacio)
    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private EstadoDisponibilidad estadoDisponibilidad = EstadoDisponibilidad.RESERVADO;

    // 1 = activo, 0 = inactivo (eliminado). Se maneja solo al eliminar o reactivar
    private Integer estatus = 1;

    // Getters y setters
    public Integer getIdAgenda() { return idAgenda; }
    public void setIdAgenda(Integer idAgenda) { this.idAgenda = idAgenda; }
    public LocalDate getFechaInicio() { return fechaInicio; }
    public void setFechaInicio(LocalDate fechaInicio) { this.fechaInicio = fechaInicio; }
    public LocalDate getFechaFin() { return fechaFin; }
    public void setFechaFin(LocalDate fechaFin) { this.fechaFin = fechaFin; }
    public LocalTime getHoraInicio() { return horaInicio; }
    public void setHoraInicio(LocalTime horaInicio) { this.horaInicio = horaInicio; }
    public LocalTime getHoraFin() { return horaFin; }
    public void setHoraFin(LocalTime horaFin) { this.horaFin = horaFin; }
    public Evento getEvento() { return evento; }
    public void setEvento(Evento evento) { this.evento = evento; }
    public Espacio getEspacio() { return espacio; }
    public void setEspacio(Espacio espacio) { this.espacio = espacio; }
    public EstadoDisponibilidad getEstadoDisponibilidad() { return estadoDisponibilidad; }
    public void setEstadoDisponibilidad(EstadoDisponibilidad estadoDisponibilidad) { this.estadoDisponibilidad = estadoDisponibilidad; }

    public Integer getEstatus() { return estatus; }
    public void setEstatus(Integer estatus) { this.estatus = estatus; }

    @Override
    public String toString() {
        return "Agenda [idAgenda=" + idAgenda + ", fechaInicio=" + fechaInicio + ", fechaFin=" + fechaFin + ", horaInicio=" + horaInicio
                + ", horaFin=" + horaFin + ", estadoDisponibilidad=" + estadoDisponibilidad + "]";
    }
}
