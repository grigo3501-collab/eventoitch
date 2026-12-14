package itch.tspw.service;

import java.time.LocalDate;
import java.util.List;
import itch.tspw.model.Clima;
import itch.tspw.model.DecisionClima;

public interface IClimaService {
    List<Clima> buscarTodas();
    // Filtra por evento y/o solo las que tienen riesgo (si un filtro viene en null, no se aplica)
    List<Clima> buscar(Integer idEvento, Boolean soloRiesgo);
    Clima buscarPorId(Integer id);
    /*
     * Consulta la API del clima para un evento y guarda el resultado.
     *  - fecha: día del evento a consultar; si viene null se usa el próximo día del evento.
     *  - ciudad: si viene vacía se usa la ciudad configurada (Chilpancingo).
     * Si el evento es al aire libre, analiza si hay riesgo.
     */
    Clima consultar(Integer idEvento, LocalDate fecha, String ciudad);
    /*
     * Guarda la decisión del organizador ante un riesgo y la aplica al evento.
     *  - idEspacio solo se usa cuando la decisión es CAMBIAR_UBICACION.
     * Si se cancela o se reprograma, se avisa a los inscritos.
     */
    Clima decidir(Integer idClima, DecisionClima decision, Integer idEspacio);
    void eliminar(Integer id);
    int getUmbralLluvia();
    int getUmbralViento();
    String getCiudadPredeterminada();
}
