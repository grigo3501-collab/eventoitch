package itch.tspw.model;

// Estados posibles de un evento (se guardan como texto en MySQL)
public enum EstadoEvento {
    PROGRAMADO,
    EN_RIESGO,
    MANTENIDO,
    REPROGRAMADO,
    CAMBIO_UBICACION,
    CANCELADO,
    FINALIZADO
}
