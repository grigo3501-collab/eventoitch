package itch.tspw.dto;

import itch.tspw.model.Constancia;
import itch.tspw.model.Inscripcion;

// Un renglón de la pantalla "Generar constancias": un inscrito y si puede recibir constancia
public class FilaElegibilidad {
    private Inscripcion inscripcion;
    private int diasAsistidos;
    private int diasEvento;
    private int porcentaje;          // % de días que asistió
    private boolean elegible;        // true si alcanza el mínimo de asistencia
    private Constancia constancia;   // la constancia que ya tiene (o null)

    public FilaElegibilidad(Inscripcion inscripcion, int diasAsistidos, int diasEvento, int minimo, Constancia constancia) {
        this.inscripcion = inscripcion;
        this.diasAsistidos = diasAsistidos;
        this.diasEvento = diasEvento;
        this.porcentaje = diasEvento == 0 ? 0 : Math.round(diasAsistidos * 100f / diasEvento);
        this.elegible = diasEvento > 0 && diasAsistidos > 0 && porcentaje >= minimo;
        this.constancia = constancia;
    }

    public Inscripcion getInscripcion() { return inscripcion; }
    public int getDiasAsistidos() { return diasAsistidos; }
    public int getDiasEvento() { return diasEvento; }
    public int getPorcentaje() { return porcentaje; }
    public boolean isElegible() { return elegible; }
    public Constancia getConstancia() { return constancia; }
}
