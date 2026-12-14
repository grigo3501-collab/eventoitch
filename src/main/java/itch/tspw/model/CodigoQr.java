package itch.tspw.model;

import java.time.LocalDateTime;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Lob;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "codigos_qr")
public class CodigoQr {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer idCodigoQr;

    // Cada inscripción tiene un solo código QR
    @OneToOne
    @JoinColumn(name = "idInscripcion", unique = true)
    private Inscripcion inscripcion;

    // Texto cifrado (SHA-256) que va dentro del QR; es lo que se valida al leerlo
    @Column(nullable = false, unique = true, length = 64)
    private String codigoHash;

    // Imagen del QR lista para ponerse en el src de una imagen: "data:image/png;base64,...."
    @Lob
    @Column(columnDefinition = "LONGTEXT")
    private String qrImagenBase64Url;

    private LocalDateTime fechaGeneracion;

    // Después de esta fecha el QR ya no sirve (último día del evento a las 23:59)
    private LocalDateTime fechaExpiracion;

    // true cuando ya se leyó al menos una vez para registrar asistencia
    private Boolean fueUsado = false;

    // Getters y setters
    public Integer getIdCodigoQr() { return idCodigoQr; }
    public void setIdCodigoQr(Integer idCodigoQr) { this.idCodigoQr = idCodigoQr; }
    public Inscripcion getInscripcion() { return inscripcion; }
    public void setInscripcion(Inscripcion inscripcion) { this.inscripcion = inscripcion; }
    public String getCodigoHash() { return codigoHash; }
    public void setCodigoHash(String codigoHash) { this.codigoHash = codigoHash; }
    public String getQrImagenBase64Url() { return qrImagenBase64Url; }
    public void setQrImagenBase64Url(String qrImagenBase64Url) { this.qrImagenBase64Url = qrImagenBase64Url; }
    public LocalDateTime getFechaGeneracion() { return fechaGeneracion; }
    public void setFechaGeneracion(LocalDateTime fechaGeneracion) { this.fechaGeneracion = fechaGeneracion; }
    public LocalDateTime getFechaExpiracion() { return fechaExpiracion; }
    public void setFechaExpiracion(LocalDateTime fechaExpiracion) { this.fechaExpiracion = fechaExpiracion; }
    public Boolean getFueUsado() { return fueUsado; }
    public void setFueUsado(Boolean fueUsado) { this.fueUsado = fueUsado; }

    // ¿Ya pasó la fecha de expiración? (se usa en las vistas)
    public boolean isExpirado() {
        return fechaExpiracion != null && LocalDateTime.now().isAfter(fechaExpiracion);
    }

    @Override
    public String toString() {
        return "CodigoQr [idCodigoQr=" + idCodigoQr + ", codigoHash=" + codigoHash + ", fueUsado=" + fueUsado + "]";
    }
}
