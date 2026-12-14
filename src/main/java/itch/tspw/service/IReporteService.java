package itch.tspw.service;

import java.time.LocalDate;
import java.util.List;
import itch.tspw.dto.ResumenReporte;
import itch.tspw.model.Reporte;
import itch.tspw.model.TipoReporte;

public interface IReporteService {
    List<Reporte> buscarTodos();
    List<Reporte> buscarPorTipo(TipoReporte tipo);
    Reporte buscarPorId(Integer id);
    /*
     * Calcula las métricas sin guardar nada.
     *  - GENERAL: todos los eventos (si llegan desde/hasta, solo los que tienen días en ese rango).
     *  - POR_EVENTO: un solo evento con su asistencia día por día.
     * Lanza IllegalStateException si faltan datos.
     */
    ResumenReporte calcular(TipoReporte tipo, Integer idEvento, LocalDate desde, LocalDate hasta);
    // Calcula y guarda el reporte (parámetros del filtro + resumen en texto)
    Reporte generar(TipoReporte tipo, Integer idEvento, LocalDate desde, LocalDate hasta);
    // Vuelve a calcular las métricas de un reporte guardado con sus mismos filtros
    ResumenReporte resumenDe(Reporte reporte);
    void eliminar(Integer id);
}
