package itch.tspw.model;

import java.util.List;

// Estado de la inscripción de un usuario a un evento
public enum EstadoInscripcion {
    INSCRITO,         // tiene lugar dentro del cupo
    CANCELADO,        // canceló su inscripción (libera su lugar)
    EN_LISTA_ESPERA,  // el cupo estaba lleno; sube a INSCRITO si alguien cancela
    SOLICITADA,       // el INVITADO pidió inscribirse; falta que el organizador la acepte
    RECHAZADA;        // el organizador no aceptó la solicitud

    // Estados que ya no cuentan como inscripción activa
    public static final List<EstadoInscripcion> INACTIVOS = List.of(CANCELADO, RECHAZADA);
}
