package itch.tspw.service;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import itch.tspw.model.Agenda;
import itch.tspw.model.DiaExcepcion;

/*
 * Reglas del calendario: los eventos son de lunes a viernes,
 * salvo los sábados y domingos que el ADMINISTRADOR habilita como excepción.
 */
public interface ICalendarioService {
    List<DiaExcepcion> buscarExcepciones();
    Set<LocalDate> fechasExcepcion();
    // true si ese día se puede agendar (lunes a viernes o fin de semana habilitado)
    boolean esDiaHabil(LocalDate fecha);
    // Los días que dura un evento según sus agendas (sin fines de semana no habilitados)
    List<LocalDate> diasDelEvento(List<Agenda> agendas);
    // Habilita un sábado o domingo. Lanza IllegalStateException si no es fin de semana o ya existe
    void habilitar(LocalDate fecha, String motivo);
    void eliminarExcepcion(Integer id);
}
