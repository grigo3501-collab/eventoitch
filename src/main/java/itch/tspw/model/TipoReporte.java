package itch.tspw.model;

// Tipos de reporte que se pueden generar
public enum TipoReporte {
    GENERAL,     // estadísticas globales de todos los eventos (se puede filtrar por fechas)
    POR_EVENTO   // métricas detalladas de un solo evento (asistencia por día, etc.)
}
