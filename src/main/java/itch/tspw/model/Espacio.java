package itch.tspw.model;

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
 * Borrado lógico (estatus 1 = activo, 0 = inactivo):
 *  - @SQLDelete: al eliminar NO se borra el registro, solo se cambia su estatus a 0.
 *  - @SQLRestriction: todas las consultas traen solo los registros con estatus = 1.
 */
@SQLDelete(sql = "UPDATE espacios SET estatus = 0 WHERE id_espacio = ?")
@SQLRestriction("estatus = 1")
@Entity
@Table(name = "espacios")
public class Espacio {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer idEspacio;

    @Column(nullable = false, length = 100)
    private String nombre;              // Ej. Auditorio, Cancha, Lab. Cómputo

    @Column(length = 150)
    private String fotoLugar = "no-image.png"; // Nombre del archivo de la foto

    @Enumerated(EnumType.STRING)        // Guarda el texto (AULA, AUDITORIO...) y no un número
    @Column(length = 20)
    private TipoEspacio tipo;

    private Integer capacidad;          // Número de personas

    private Boolean esAlAireLibre = false;

    @Column(length = 150)
    private String ubicacionFisica;     // Ej. "Edificio A, planta baja"

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private EstadoEspacio estado = EstadoEspacio.DISPONIBLE; // DISPONIBLE o MANTENIMIENTO

    // 1 = activo, 0 = inactivo (eliminado). Se maneja solo al eliminar o reactivar
    private Integer estatus = 1;

    // Getters y setters
    public Integer getIdEspacio() { return idEspacio; }
    public void setIdEspacio(Integer idEspacio) { this.idEspacio = idEspacio; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getFotoLugar() { return fotoLugar; }
    public void setFotoLugar(String fotoLugar) { this.fotoLugar = fotoLugar; }
    public TipoEspacio getTipo() { return tipo; }
    public void setTipo(TipoEspacio tipo) { this.tipo = tipo; }
    public Integer getCapacidad() { return capacidad; }
    public void setCapacidad(Integer capacidad) { this.capacidad = capacidad; }
    public Boolean getEsAlAireLibre() { return esAlAireLibre; }
    public void setEsAlAireLibre(Boolean esAlAireLibre) { this.esAlAireLibre = esAlAireLibre; }
    public String getUbicacionFisica() { return ubicacionFisica; }
    public void setUbicacionFisica(String ubicacionFisica) { this.ubicacionFisica = ubicacionFisica; }
    public EstadoEspacio getEstado() { return estado; }
    public void setEstado(EstadoEspacio estado) { this.estado = estado; }

    public Integer getEstatus() { return estatus; }
    public void setEstatus(Integer estatus) { this.estatus = estatus; }

    @Override
    public String toString() {
        return "Espacio [idEspacio=" + idEspacio + ", nombre=" + nombre + ", tipo=" + tipo
                + ", capacidad=" + capacidad + ", estado=" + estado + "]";
    }
}
