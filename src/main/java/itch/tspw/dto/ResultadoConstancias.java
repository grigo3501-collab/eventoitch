package itch.tspw.dto;

// Cuántas constancias se generaron al presionar "Generar"
public class ResultadoConstancias {
    private int nuevas;        // se crearon por primera vez
    private int reactivadas;   // existían eliminadas (estatus 0) y se reactivaron
    private int yaExistian;    // el estudiante ya tenía su constancia
    private int noElegibles;   // no alcanzaron el mínimo de asistencia

    public void sumarNueva() { nuevas++; }
    public void sumarReactivada() { reactivadas++; }
    public void sumarYaExistia() { yaExistian++; }
    public void sumarNoElegible() { noElegibles++; }

    public int getNuevas() { return nuevas; }
    public int getReactivadas() { return reactivadas; }
    public int getYaExistian() { return yaExistian; }
    public int getNoElegibles() { return noElegibles; }

    // Texto para el mensaje verde de la pantalla
    public String getMensaje() {
        return "Constancias generadas: " + nuevas + " nuevas, " + reactivadas + " reactivadas, "
                + yaExistian + " ya existían, " + noElegibles + " sin la asistencia mínima";
    }
}
