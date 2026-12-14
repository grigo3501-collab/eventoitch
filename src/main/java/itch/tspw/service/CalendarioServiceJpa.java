package itch.tspw.service;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import itch.tspw.model.Agenda;
import itch.tspw.model.DiaExcepcion;
import itch.tspw.repository.DiaExcepcionRepository;
import itch.tspw.util.Fechas;

@Service
public class CalendarioServiceJpa implements ICalendarioService {

    @Autowired
    private DiaExcepcionRepository excepcionRepo;

    public List<DiaExcepcion> buscarExcepciones() { return excepcionRepo.findAllByOrderByFechaAsc(); }

    public Set<LocalDate> fechasExcepcion() {
        Set<LocalDate> fechas = new HashSet<>();
        for (DiaExcepcion d : excepcionRepo.findAll()) fechas.add(d.getFecha());
        return fechas;
    }

    public boolean esDiaHabil(LocalDate fecha) { return Fechas.esDiaHabil(fecha, fechasExcepcion()); }

    public List<LocalDate> diasDelEvento(List<Agenda> agendas) { return Fechas.diasHabiles(agendas, fechasExcepcion()); }

    public void habilitar(LocalDate fecha, String motivo) {
        if (fecha == null) throw new IllegalStateException("Selecciona la fecha");
        if (fecha.getDayOfWeek() != DayOfWeek.SATURDAY && fecha.getDayOfWeek() != DayOfWeek.SUNDAY) {
            throw new IllegalStateException("Solo se habilitan sábados o domingos (de lunes a viernes ya se puede agendar)");
        }
        if (excepcionRepo.existsByFecha(fecha)) throw new IllegalStateException("Ese día ya está habilitado");
        // Si existía eliminado (estatus 0), se reactiva en vez de crear otro
        DiaExcepcion d = excepcionRepo.buscarInactivo(fecha);
        if (d == null) d = new DiaExcepcion();
        d.setFecha(fecha);
        d.setMotivo(motivo);
        d.setEstatus(1);
        excepcionRepo.save(d);
    }

    // Borrado lógico: deleteById ejecuta el UPDATE ... SET estatus = 0 de @SQLDelete
    public void eliminarExcepcion(Integer id) { excepcionRepo.deleteById(id); }
}
