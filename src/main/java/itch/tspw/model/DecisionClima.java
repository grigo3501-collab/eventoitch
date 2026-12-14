package itch.tspw.model;

// Qué decidió el organizador después de ver el pronóstico
public enum DecisionClima {
    NO_APLICA,          // no hubo riesgo, no hay nada que decidir
    PENDIENTE,          // hay riesgo y el organizador todavía no decide
    MANTENER,           // se hace igual
    CAMBIAR_UBICACION,  // se mueve a otro espacio
    REPROGRAMAR,        // se cambia de fecha
    CANCELAR            // se cancela
}
