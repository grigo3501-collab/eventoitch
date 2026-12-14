package itch.tspw.service;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import itch.tspw.model.Agenda;

public interface IAgendaService {
    List<Agenda> buscarTodas();
    Agenda buscarPorId(Integer id);
    List<Agenda> buscarPorFecha(LocalDate fecha);                          // agendas que incluyen ese día
    List<Agenda> buscarPorRangoFechas(LocalDate desde, LocalDate hasta);   // agendas que caen en el rango
    List<Agenda> buscarPorHora(LocalTime hora);
    List<Agenda> buscarPorRangoHoras(LocalTime desde, LocalTime hasta);
    List<Agenda> buscarPorTituloEvento(String titulo);
    List<Agenda> buscarPorNombreEspacio(String nombre);
    List<Agenda> buscarPorEvento(Integer idEvento);                        // agendas no canceladas de un evento
    List<Agenda> buscarQueEmpiezanEl(LocalDate fecha);                     // para recordatorios
    boolean eventoTieneAgendaEl(Integer idEvento, LocalDate dia);          // ¿el evento se realiza ese día?
    List<Agenda> buscarPorEventoYDia(Integer idEvento, LocalDate dia);     // agendas del evento ese día (con su horario)
    // Guarda. Si es nuevo y existía uno ELIMINADO (estatus 0) con el mismo evento, espacio, fecha y hora de inicio, lo reactiva
    // con los datos nuevos en vez de crear otro. Regresa true si se reactivó.
    boolean guardar(Agenda agenda);
    void eliminar(Integer id);
    boolean existePorEvento(Integer idEvento);   // true si el evento está en la agenda
    boolean existePorEspacio(Integer idEspacio); // true si el espacio está en la agenda
    boolean hayTraslape(Agenda agenda);          // true si el espacio ya está ocupado en esas fechas y horario
}
