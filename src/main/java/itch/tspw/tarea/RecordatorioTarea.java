package itch.tspw.tarea;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import itch.tspw.model.Agenda;
import itch.tspw.service.IAgendaService;
import itch.tspw.service.INotificacionService;

/*
 * Tarea programada: todos los días a las 8:00 a.m. busca los eventos que empiezan
 * mañana y les manda un recordatorio a sus inscritos.
 * Necesita @EnableScheduling en EventoitchApplication.
 */
@Component
public class RecordatorioTarea {

    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    @Autowired
    private IAgendaService agendaService;
    @Autowired
    private INotificacionService notificacionService;

    // cron: segundo minuto hora día mes díaSemana  ->  "0 0 8 * * *" = diario a las 8:00
    @Scheduled(cron = "0 0 8 * * *")
    public void enviarRecordatorios() {
        LocalDate manana = LocalDate.now().plusDays(1);
        for (Agenda a : agendaService.buscarQueEmpiezanEl(manana)) {
            notificacionService.notificarInscritosDeEvento(a.getEvento(),
                    "Recordatorio: " + a.getEvento().getTitulo(),
                    "Mañana " + manana.format(FECHA) + " empieza el evento \"" + a.getEvento().getTitulo()
                    + "\" a las " + a.getHoraInicio() + " en " + a.getEspacio().getNombre()
                    + ". No olvides llevar tu código QR.");
        }
    }
}
