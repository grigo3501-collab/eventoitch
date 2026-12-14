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
import jakarta.persistence.Transient;

/*
 * Borrado lógico (estatus 1 = activo, 0 = inactivo):
 *  - @SQLDelete: al eliminar NO se borra el registro, solo se cambia su estatus a 0.
 *  - @SQLRestriction: todas las consultas traen solo los registros con estatus = 1.
 */
@SQLDelete(sql = "UPDATE notificaciones SET estatus = 0 WHERE id_notificacion = ?")
@SQLRestriction("estatus = 1")
@Entity
@Table(name = "notificaciones")
public class Notificacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer idNotificacion;

    // A quién va dirigida
    @ManyToOne
    @JoinColumn(name = "idUsuario")
    private Usuario usuario;

    @Column(nullable = false, length = 150)
    private String titulo;

    @Column(length = 500)
    private String mensaje;

    @Enumerated(EnumType.STRING)
    @Column(length = 10)
    private TipoNotificacion tipo;      // EMAIL o SISTEMA

    private LocalDateTime fechaEnvio;

    private Boolean leido = false;

    // 1 = activo, 0 = inactivo (eliminado). Se maneja solo al eliminar o reactivar
    private Integer estatus = 1;

    // Getters y setters
    public Integer getIdNotificacion() { return idNotificacion; }
    public void setIdNotificacion(Integer idNotificacion) { this.idNotificacion = idNotificacion; }
    public Usuario getUsuario() { return usuario; }
    public void setUsuario(Usuario usuario) { this.usuario = usuario; }
    public String getTitulo() { return titulo; }
    public void setTitulo(String titulo) { this.titulo = titulo; }
    public String getMensaje() { return mensaje; }
    public void setMensaje(String mensaje) { this.mensaje = mensaje; }
    public TipoNotificacion getTipo() { return tipo; }
    public void setTipo(TipoNotificacion tipo) { this.tipo = tipo; }
    public LocalDateTime getFechaEnvio() { return fechaEnvio; }
    public void setFechaEnvio(LocalDateTime fechaEnvio) { this.fechaEnvio = fechaEnvio; }
    public Boolean getLeido() { return leido; }
    public void setLeido(Boolean leido) { this.leido = leido; }

    public Integer getEstatus() { return estatus; }
    public void setEstatus(Integer estatus) { this.estatus = estatus; }

    @Override
    public String toString() {
        return "Notificacion [idNotificacion=" + idNotificacion + ", titulo=" + titulo + ", tipo=" + tipo + ", leido=" + leido + "]";
    }

    /*
     * Título y mensaje como los ve el ORGANIZADOR / ADMINISTRADOR en la lista de notificaciones.
     * El mensaje se guarda dirigido al usuario ("Quedaste INSCRITO..."); aquí se cambia
     * a tercera persona con su nombre ("Angel quedó INSCRITO..."). No se guarda en la base.
     */
    @Transient
    public String getTituloGestor() {
        if (titulo == null) return null;
        return titulo.replace("Estás en lista de espera", "En lista de espera");
    }

    @Transient
    public String getMensajeGestor() {
        if (mensaje == null) return null;
        String n = (usuario != null) ? usuario.getNombreCompleto() : "El participante";
        return mensaje
                .replace("Enviaste tu solicitud", n + " envió su solicitud")
                .replace("Te avisaremos cuando el organizador la revise.", "Falta que el organizador la revise.")
                .replace("Tu solicitud para el evento", "La solicitud de " + n + " para el evento")
                .replace("Quedaste INSCRITO", n + " quedó INSCRITO")
                .replace("Quedaste en el lugar", n + " quedó en el lugar")
                .replace("Tu código QR ya está disponible.", "Su código QR ya está disponible.")
                .replace("te avisaremos si se libera un lugar.", "se le avisará si se libera un lugar.")
                .replace("Se canceló tu inscripción", "Se canceló la inscripción de " + n)
                .replace("Pasaste de la lista de espera", n + " pasó de la lista de espera")
                .replace("Ya puedes descargar tu constancia", n + " ya puede descargar su constancia")
                .replace("Te avisaremos las nuevas fechas.", "Se avisarán las nuevas fechas.");
    }
}
