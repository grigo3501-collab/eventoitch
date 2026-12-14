package itch.tspw.model;

// Estado de una reserva en la agenda.
// Las CANCELADAS no cuentan para el control de traslape (liberan el espacio).
public enum EstadoDisponibilidad {
    RESERVADO,
    CONFIRMADO,
    CANCELADO
}
