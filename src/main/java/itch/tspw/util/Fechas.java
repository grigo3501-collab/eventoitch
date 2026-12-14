package itch.tspw.util;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;
import itch.tspw.model.Agenda;

// Utilidades de fechas que usan las constancias y los reportes
public class Fechas {

    private static final DateTimeFormatter LARGA =
            DateTimeFormatter.ofPattern("d 'de' MMMM 'de' yyyy", Locale.forLanguageTag("es-MX"));

    /*
     * Días que ocupan las agendas, ordenados y sin repetir.
     * Cuentan de lunes a viernes, y los sábados o domingos que el administrador habilitó (excepciones).
     */
    public static List<LocalDate> diasHabiles(List<Agenda> agendas, Set<LocalDate> excepciones) {
        TreeSet<LocalDate> dias = new TreeSet<>();
        for (Agenda a : agendas) {
            for (LocalDate d = a.getFechaInicio(); !d.isAfter(a.getFechaFin()); d = d.plusDays(1)) {
                if (esDiaHabil(d, excepciones)) dias.add(d);
            }
        }
        return new ArrayList<>(dias);
    }

    // true si es de lunes a viernes, o si es un sábado/domingo habilitado
    public static boolean esDiaHabil(LocalDate d, Set<LocalDate> excepciones) {
        boolean finDeSemana = d.getDayOfWeek() == DayOfWeek.SATURDAY || d.getDayOfWeek() == DayOfWeek.SUNDAY;
        return !finDeSemana || (excepciones != null && excepciones.contains(d));
    }

    // Ej. 25 de noviembre de 2026
    public static String larga(LocalDate fecha) {
        return fecha == null ? "" : fecha.format(LARGA);
    }

    // Ej. "el 25 de noviembre de 2026" o "del 24 al 26 de noviembre de 2026"
    public static String periodo(LocalDate inicio, LocalDate fin) {
        if (inicio == null) return "";
        if (fin == null || fin.equals(inicio)) return "el " + larga(inicio);
        if (inicio.getYear() == fin.getYear() && inicio.getMonth() == fin.getMonth()) {
            return "del " + inicio.getDayOfMonth() + " al " + larga(fin);
        }
        return "del " + larga(inicio) + " al " + larga(fin);
    }
}
