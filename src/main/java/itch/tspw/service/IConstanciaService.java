package itch.tspw.service;

import java.util.List;
import itch.tspw.dto.FilaElegibilidad;
import itch.tspw.dto.ResultadoConstancias;
import itch.tspw.model.Constancia;
import itch.tspw.model.PlantillaConstancia;

public interface IConstanciaService {
    List<Constancia> buscarTodas();
    // Filtra por evento o por nombre del participante (si un filtro viene vacío, no se aplica)
    List<Constancia> buscar(Integer idEvento, String nombre);
    // Las constancias de un usuario ("Mis constancias")
    List<Constancia> buscarPorUsuario(Integer idUsuario);
    Constancia buscarPorId(Integer id);
    Constancia buscarPorFolio(String folio);
    long contarPorEvento(Integer idEvento);
    // Inscritos del evento con sus días de asistencia y si pueden recibir constancia
    List<FilaElegibilidad> elegibilidad(Integer idEvento);
    /*
     * Genera las constancias del evento para los inscritos que alcanzan el % de asistencia
     * que el organizador definió para ese evento. Si idInscripcion no es null, solo genera la de ese participante.
     * Lanza IllegalStateException si el evento no ha terminado o está cancelado.
     */
    ResultadoConstancias generar(Integer idEvento, Integer idInscripcion, PlantillaConstancia plantilla);
    // Crea el PDF de la constancia al momento (no se guarda en disco)
    byte[] generarPdf(Constancia constancia);
    void eliminar(Integer id);
    // % de asistencia que pide el evento (o el general si el evento no tiene)
    int getAsistenciaMinima(Integer idEvento);
}
