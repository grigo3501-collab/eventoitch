package itch.tspw.service;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import itch.tspw.model.Agenda;
import itch.tspw.model.EstadoDisponibilidad;
import itch.tspw.repository.AgendaRepository;
import itch.tspw.repository.DiaExcepcionRepository;

@Service
public class AgendaServiceJpa implements IAgendaService {

    @Autowired
    private AgendaRepository agendaRepo;
    @Autowired
    private DiaExcepcionRepository excepcionRepo; // sábados y domingos habilitados por el administrador

    public List<Agenda> buscarTodas() { return agendaRepo.findAllByOrderByFechaInicioAscHoraInicioAsc(); }

    public Agenda buscarPorId(Integer id) { return agendaRepo.findById(id).orElse(null); }

    public List<Agenda> buscarPorFecha(LocalDate fecha) {
        // La misma fecha va dos veces: fechaInicio <= fecha  y  fechaFin >= fecha
        return agendaRepo.findByFechaInicioLessThanEqualAndFechaFinGreaterThanEqualOrderByFechaInicioAscHoraInicioAsc(fecha, fecha);
    }

    public List<Agenda> buscarPorRangoFechas(LocalDate desde, LocalDate hasta) {
        // Se cruzan con el rango: fechaInicio <= hasta  y  fechaFin >= desde
        return agendaRepo.findByFechaInicioLessThanEqualAndFechaFinGreaterThanEqualOrderByFechaInicioAscHoraInicioAsc(hasta, desde);
    }

    public List<Agenda> buscarPorHora(LocalTime hora) {
        // La misma hora va dos veces: horaInicio <= hora  y  horaFin >= hora
        return agendaRepo.findByHoraInicioLessThanEqualAndHoraFinGreaterThanEqualOrderByFechaInicioAscHoraInicioAsc(hora, hora);
    }

    public List<Agenda> buscarPorRangoHoras(LocalTime desde, LocalTime hasta) {
        return agendaRepo.findByHoraInicioBetweenOrderByFechaInicioAscHoraInicioAsc(desde, hasta);
    }

    public List<Agenda> buscarPorTituloEvento(String titulo) {
        return agendaRepo.findByEvento_TituloContainingIgnoreCaseOrderByFechaInicioAscHoraInicioAsc(titulo);
    }

    public List<Agenda> buscarPorNombreEspacio(String nombre) {
        return agendaRepo.findByEspacio_NombreContainingIgnoreCaseOrderByFechaInicioAscHoraInicioAsc(nombre);
    }

    public List<Agenda> buscarPorEvento(Integer idEvento) {
        return agendaRepo.findByEvento_IdEventoAndEstadoDisponibilidadNotOrderByFechaInicioAsc(
                idEvento, EstadoDisponibilidad.CANCELADO);
    }

    public List<Agenda> buscarQueEmpiezanEl(LocalDate fecha) {
        return agendaRepo.findByFechaInicioAndEstadoDisponibilidadNot(fecha, EstadoDisponibilidad.CANCELADO);
    }

    public boolean eventoTieneAgendaEl(Integer idEvento, LocalDate dia) {
        return !buscarPorEventoYDia(idEvento, dia).isEmpty();
    }

    public List<Agenda> buscarPorEventoYDia(Integer idEvento, LocalDate dia) {
        // Sábados y domingos no hay evento (aunque estén entre la fecha de inicio y la de fin),
        // a menos que el administrador haya habilitado ese día
        boolean finDeSemana = dia.getDayOfWeek() == java.time.DayOfWeek.SATURDAY || dia.getDayOfWeek() == java.time.DayOfWeek.SUNDAY;
        if (finDeSemana && !excepcionRepo.existsByFecha(dia)) return List.of();
        return agendaRepo.findByEvento_IdEventoAndFechaInicioLessThanEqualAndFechaFinGreaterThanEqualAndEstadoDisponibilidadNot(
                idEvento, dia, dia, EstadoDisponibilidad.CANCELADO);
    }

    public boolean guardar(Agenda agenda) {
        boolean reactivada = false;
        if (agenda.getIdAgenda() == null) {
            Agenda inactiva = agendaRepo.buscarInactiva(agenda.getEvento().getIdEvento(),
                    agenda.getEspacio().getIdEspacio(), agenda.getFechaInicio(), agenda.getHoraInicio());
            if (inactiva != null) {
                agenda.setIdAgenda(inactiva.getIdAgenda()); // usa el mismo registro
                reactivada = true;
            }
        }
        agenda.setEstatus(1);
        agendaRepo.save(agenda);
        return reactivada;
    }

    // Borrado lógico: deleteById ejecuta el UPDATE ... SET estatus = 0 de @SQLDelete
    public void eliminar(Integer id) { agendaRepo.deleteById(id); }

    public boolean existePorEvento(Integer idEvento) {
        return agendaRepo.existsByEvento_IdEvento(idEvento);
    }

    public boolean existePorEspacio(Integer idEspacio) {
        return agendaRepo.existsByEspacio_IdEspacio(idEspacio);
    }

    public boolean hayTraslape(Agenda agenda) {
        // Una reserva cancelada no ocupa el espacio, así que nunca choca
        if (agenda.getEstadoDisponibilidad() == EstadoDisponibilidad.CANCELADO) return false;
        long cruces = agendaRepo.contarTraslapes(
                agenda.getEspacio().getIdEspacio(),
                agenda.getFechaInicio(), agenda.getFechaFin(),
                agenda.getHoraInicio(), agenda.getHoraFin(),
                EstadoDisponibilidad.CANCELADO, agenda.getIdAgenda());
        return cruces > 0;
    }
}
