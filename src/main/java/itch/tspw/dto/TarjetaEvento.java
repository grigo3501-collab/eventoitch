package itch.tspw.dto;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import itch.tspw.model.Agenda;
import itch.tspw.model.Evento;

// Un evento presente o futuro en la página de inicio, con sus fechas y horarios
public class TarjetaEvento {
    private Evento evento;
    private LocalDate primerDia;
    private LocalDate ultimoDia;
    private List<Agenda> agendas = new ArrayList<>();
    private long inscritos;
    private String miEstado;   // estado de la inscripción del usuario de la sesión (o null si no está inscrito)

    public TarjetaEvento(Evento evento, List<LocalDate> dias, List<Agenda> agendas, long inscritos, String miEstado) {
        this.evento = evento;
        this.primerDia = dias.isEmpty() ? null : dias.get(0);
        this.ultimoDia = dias.isEmpty() ? null : dias.get(dias.size() - 1);
        this.agendas = agendas;
        this.inscritos = inscritos;
        this.miEstado = miEstado;
    }

    // Lugares libres (null si no tiene cupo máximo)
    public Long getLugaresLibres() {
        return evento.getCupoMaximo() == null ? null : Math.max(0, evento.getCupoMaximo() - inscritos);
    }

    // true si se está realizando hoy
    public boolean isHoy() {
        LocalDate hoy = LocalDate.now();
        return primerDia != null && !hoy.isBefore(primerDia) && !hoy.isAfter(ultimoDia);
    }

    public Evento getEvento() { return evento; }
    public LocalDate getPrimerDia() { return primerDia; }
    public LocalDate getUltimoDia() { return ultimoDia; }
    public List<Agenda> getAgendas() { return agendas; }
    public long getInscritos() { return inscritos; }
    public String getMiEstado() { return miEstado; }
}
