package itch.tspw.service;

import java.net.URI;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.util.UriComponentsBuilder;
import itch.tspw.model.Agenda;
import itch.tspw.model.Clima;
import itch.tspw.model.DecisionClima;
import itch.tspw.model.EstadoDisponibilidad;
import itch.tspw.model.EstadoEspacio;
import itch.tspw.model.EstadoEvento;
import itch.tspw.model.Espacio;
import itch.tspw.model.Evento;
import itch.tspw.repository.ClimaRepository;

@Service
public class ClimaServiceJpa implements IClimaService {

    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    // Open-Meteo da pronóstico de hoy y los siguientes 15 días (16 en total)
    private static final int DIAS_PRONOSTICO = 16;

    @Autowired
    private ClimaRepository climaRepo;
    @Autowired
    private IEventoService eventoService;
    @Autowired
    private IAgendaService agendaService;
    @Autowired
    private IEspacioService espacioService;
    @Autowired
    private INotificacionService notificacionService;
    @Autowired
    private ICalendarioService calendarioService;

    // Valores de application.properties (lo que va después de ":" es el valor si no se configura)
    @Value("${eventoitch.clima.url-pronostico:https://api.open-meteo.com/v1/forecast}")
    private String urlPronostico;
    @Value("${eventoitch.clima.url-geocodificacion:https://geocoding-api.open-meteo.com/v1/search}")
    private String urlGeocodificacion;
    @Value("${eventoitch.clima.ciudad:Chilpancingo}")
    private String ciudadPredeterminada;
    @Value("${eventoitch.clima.latitud:17.5506}")
    private Double latitudPredeterminada;
    @Value("${eventoitch.clima.longitud:-99.5024}")
    private Double longitudPredeterminada;
    @Value("${eventoitch.clima.umbral-lluvia:60}")
    private int umbralLluvia;   // % de probabilidad de lluvia a partir del cual hay riesgo
    @Value("${eventoitch.clima.umbral-viento:40}")
    private int umbralViento;   // km/h de viento a partir de los cuales hay riesgo

    // Cliente HTTP de Spring para llamar a la API (espera máximo 10 segundos)
    private final RestClient http;

    public ClimaServiceJpa() {
        SimpleClientHttpRequestFactory fabrica = new SimpleClientHttpRequestFactory();
        fabrica.setConnectTimeout(Duration.ofSeconds(10));
        fabrica.setReadTimeout(Duration.ofSeconds(10));
        this.http = RestClient.builder().requestFactory(fabrica).build();
    }

    public List<Clima> buscarTodas() { return climaRepo.findAllByOrderByFechaConsultaDesc(); }

    public List<Clima> buscar(Integer idEvento, Boolean soloRiesgo) {
        boolean riesgo = Boolean.TRUE.equals(soloRiesgo);
        if (idEvento != null && riesgo) return climaRepo.findByEvento_IdEventoAndAlertaRiesgoTrueOrderByFechaConsultaDesc(idEvento);
        if (idEvento != null) return climaRepo.findByEvento_IdEventoOrderByFechaConsultaDesc(idEvento);
        if (riesgo) return climaRepo.findByAlertaRiesgoTrueOrderByFechaConsultaDesc();
        return buscarTodas();
    }

    public Clima buscarPorId(Integer id) { return climaRepo.findById(id).orElse(null); }

    @Transactional
    public Clima consultar(Integer idEvento, LocalDate fecha, String ciudad) {
        Evento evento = (idEvento != null) ? eventoService.buscarPorId(idEvento) : null;
        if (evento == null) throw new IllegalStateException("Selecciona un evento");

        // 1) Qué día se consulta: tiene que ser un día de la agenda del evento
        TreeSet<LocalDate> dias = diasDelEvento(idEvento);
        if (dias.isEmpty()) {
            throw new IllegalStateException("El evento \"" + evento.getTitulo() + "\" todavía no tiene agenda (fechas)");
        }
        LocalDate hoy = LocalDate.now();
        if (fecha == null) {
            fecha = dias.ceiling(hoy); // el primer día del evento que sea hoy o después
            if (fecha == null) throw new IllegalStateException("El evento ya pasó: no tiene días próximos en la agenda");
        } else if (!dias.contains(fecha)) {
            throw new IllegalStateException("El evento no se realiza el " + fecha.format(FECHA));
        }
        if (fecha.isBefore(hoy)) {
            throw new IllegalStateException("El " + fecha.format(FECHA) + " ya pasó; solo se consulta el pronóstico de días futuros");
        }
        LocalDate ultimoDiaPronostico = hoy.plusDays(DIAS_PRONOSTICO - 1);
        if (fecha.isAfter(ultimoDiaPronostico)) {
            throw new IllegalStateException("El pronóstico solo está disponible para los próximos " + DIAS_PRONOSTICO
                    + " días. Para el " + fecha.format(FECHA) + " podrás consultarlo a partir del "
                    + fecha.minusDays(DIAS_PRONOSTICO - 1).format(FECHA));
        }

        // 2) Coordenadas de la ciudad
        String nombreCiudad = ciudadPredeterminada;
        double lat = latitudPredeterminada;
        double lon = longitudPredeterminada;
        if (ciudad != null && !ciudad.isBlank() && !ciudad.trim().equalsIgnoreCase(ciudadPredeterminada)) {
            Map<?, ?> lugar = buscarCiudad(ciudad.trim());
            nombreCiudad = texto(lugar.get("name")) + (lugar.get("admin1") != null ? ", " + texto(lugar.get("admin1")) : "");
            lat = numero(lugar.get("latitude"));
            lon = numero(lugar.get("longitude"));
        }

        // 3) Pronóstico de ese día
        URI uri = UriComponentsBuilder.fromUriString(urlPronostico)
                .queryParam("latitude", lat)
                .queryParam("longitude", lon)
                .queryParam("daily", "temperature_2m_max,temperature_2m_min,precipitation_probability_max,weather_code,wind_speed_10m_max")
                .queryParam("timezone", "America/Mexico_City")
                .queryParam("start_date", fecha.toString())
                .queryParam("end_date", fecha.toString())
                .build().toUri();
        Map<?, ?> respuesta = llamarApi(uri);
        Map<?, ?> diario = (Map<?, ?>) respuesta.get("daily");
        if (diario == null) throw new IllegalStateException("La API del clima no regresó el pronóstico de ese día");

        Clima c = new Clima();
        c.setEvento(evento);
        c.setCiudad(nombreCiudad);
        c.setLatitud(lat);
        c.setLongitud(lon);
        c.setFechaPronostico(fecha);
        c.setFechaConsulta(LocalDateTime.now());
        c.setTemperatura(primero(diario, "temperature_2m_max"));
        c.setTemperaturaMinima(primero(diario, "temperature_2m_min"));
        Double lluvia = primero(diario, "precipitation_probability_max");
        c.setProbabilidadLluvia(lluvia != null ? (int) Math.round(lluvia) : null);
        Double codigo = primero(diario, "weather_code");
        c.setCodigoClima(codigo != null ? codigo.intValue() : null);
        c.setCondicionClimatica(describir(c.getCodigoClima()));
        c.setVelocidadViento(primero(diario, "wind_speed_10m_max"));

        // 4) Análisis de riesgo (solo para eventos al aire libre)
        analizarRiesgo(c, evento);
        climaRepo.save(c);
        return c;
    }

    /*
     * Si el evento es al aire libre y la lluvia o el viento pasan el límite (o hay tormenta),
     * se marca "Evento en riesgo por condiciones meteorológicas" y el evento pasa a EN_RIESGO.
     * El sistema NO cancela el evento: la decisión la toma el organizador.
     */
    private void analizarRiesgo(Clima c, Evento evento) {
        boolean alAireLibre = Boolean.TRUE.equals(evento.getEsAlAireLibre())
                || (evento.getEspacio() != null && Boolean.TRUE.equals(evento.getEspacio().getEsAlAireLibre()));
        if (!alAireLibre) {
            c.setAlertaRiesgo(false);
            c.setDecision(DecisionClima.NO_APLICA);
            c.setMotivoRiesgo("El evento es bajo techo: el clima no lo pone en riesgo");
            return;
        }
        List<String> motivos = new ArrayList<>();
        if (c.getProbabilidadLluvia() != null && c.getProbabilidadLluvia() >= umbralLluvia) {
            motivos.add("probabilidad de lluvia de " + c.getProbabilidadLluvia() + "% (límite " + umbralLluvia + "%)");
        }
        if (c.getVelocidadViento() != null && c.getVelocidadViento() >= umbralViento) {
            motivos.add("viento de " + Math.round(c.getVelocidadViento()) + " km/h (límite " + umbralViento + " km/h)");
        }
        if (c.getCodigoClima() != null && c.getCodigoClima() >= 95) {
            motivos.add("tormenta eléctrica");
        }

        boolean activo = evento.getEstado() != EstadoEvento.CANCELADO && evento.getEstado() != EstadoEvento.FINALIZADO;
        if (!motivos.isEmpty()) {
            c.setAlertaRiesgo(true);
            c.setDecision(activo ? DecisionClima.PENDIENTE : DecisionClima.NO_APLICA);
            c.setMotivoRiesgo("Riesgo por " + String.join(", ", motivos));
            if (activo) {
                evento.setEstado(EstadoEvento.EN_RIESGO);
                eventoService.guardar(evento);
            }
        } else {
            c.setAlertaRiesgo(false);
            c.setDecision(DecisionClima.NO_APLICA);
            c.setMotivoRiesgo("Sin riesgo: lluvia y viento por debajo de los límites");
            // Si estaba en riesgo por una consulta anterior y ya mejoró el pronóstico, regresa a PROGRAMADO
            if (evento.getEstado() == EstadoEvento.EN_RIESGO) {
                evento.setEstado(EstadoEvento.PROGRAMADO);
                eventoService.guardar(evento);
            }
        }
    }

    @Transactional
    public Clima decidir(Integer idClima, DecisionClima decision, Integer idEspacio) {
        Clima c = buscarPorId(idClima);
        if (c == null) throw new IllegalStateException("La consulta del clima no existe");
        if (c.getDecision() != DecisionClima.PENDIENTE) {
            throw new IllegalStateException("Esta consulta no tiene una decisión pendiente");
        }
        if (decision == null || decision == DecisionClima.PENDIENTE || decision == DecisionClima.NO_APLICA) {
            throw new IllegalStateException("Selecciona qué hacer con el evento");
        }
        Evento evento = c.getEvento();
        String titulo = evento.getTitulo();
        // Motivo corto para las notificaciones, ej. "probabilidad de lluvia de 85%"
        String motivo = c.getMotivoRiesgo() == null ? "mal clima"
                : c.getMotivoRiesgo().replaceFirst("^Riesgo por ", "").replaceAll(" \\(límite [^)]*\\)", "");

        switch (decision) {
            case MANTENER -> {
                evento.setEstado(EstadoEvento.MANTENIDO);
                eventoService.guardar(evento);
            }
            case CAMBIAR_UBICACION -> {
                Espacio nuevo = (idEspacio != null) ? espacioService.buscarPorId(idEspacio) : null;
                if (nuevo == null) throw new IllegalStateException("Selecciona el nuevo espacio");
                if (evento.getEspacio() != null && nuevo.getIdEspacio().equals(evento.getEspacio().getIdEspacio())) {
                    throw new IllegalStateException("Elige un espacio diferente al actual");
                }
                if (nuevo.getEstado() == EstadoEspacio.MANTENIMIENTO) {
                    throw new IllegalStateException("El espacio " + nuevo.getNombre() + " está en mantenimiento");
                }
                // Todas las fechas del evento se pasan al nuevo espacio, revisando que esté libre
                List<Agenda> agendas = agendaService.buscarPorEvento(evento.getIdEvento());
                for (Agenda a : agendas) {
                    a.setEspacio(nuevo);
                    if (agendaService.hayTraslape(a)) {
                        // La excepción deshace todos los cambios (@Transactional)
                        throw new IllegalStateException("El espacio " + nuevo.getNombre() + " ya está reservado del "
                                + a.getFechaInicio().format(FECHA) + " al " + a.getFechaFin().format(FECHA)
                                + " de " + a.getHoraInicio() + " a " + a.getHoraFin() + ". Elige otro espacio");
                    }
                }
                for (Agenda a : agendas) agendaService.guardar(a);
                evento.setEspacio(nuevo);
                // Si el nuevo espacio es bajo techo, el evento deja de ser al aire libre
                evento.setEsAlAireLibre(Boolean.TRUE.equals(nuevo.getEsAlAireLibre()));
                evento.setEstado(EstadoEvento.CAMBIO_UBICACION);
                eventoService.guardar(evento);
                notificacionService.notificarInscritosDeEvento(evento, "Cambio de ubicación: " + titulo,
                        "Por condiciones meteorológicas (" + motivo + "), el evento \"" + titulo
                        + "\" se realizará ahora en " + nuevo.getNombre()
                        + (nuevo.getUbicacionFisica() != null ? " (" + nuevo.getUbicacionFisica() + ")" : "") + ".");
            }
            case REPROGRAMAR -> {
                evento.setEstado(EstadoEvento.REPROGRAMADO);
                eventoService.guardar(evento);
                notificacionService.notificarInscritosDeEvento(evento, "Evento reprogramado: " + titulo,
                        "Por condiciones meteorológicas (" + motivo + "), el evento \"" + titulo
                        + "\" se reprogramará. Te avisaremos las nuevas fechas.");
            }
            case CANCELAR -> {
                evento.setEstado(EstadoEvento.CANCELADO);
                eventoService.guardar(evento);
                // Se liberan los espacios que tenía reservados
                for (Agenda a : agendaService.buscarPorEvento(evento.getIdEvento())) {
                    a.setEstadoDisponibilidad(EstadoDisponibilidad.CANCELADO);
                    agendaService.guardar(a);
                }
                notificacionService.notificarInscritosDeEvento(evento, "Evento cancelado: " + titulo,
                        "El evento \"" + titulo + "\" se canceló por condiciones meteorológicas (" + motivo + ").");
            }
            default -> { }
        }
        c.setDecision(decision);
        c.setFechaDecision(LocalDateTime.now());
        climaRepo.save(c);
        return c;
    }

    // Borrado lógico: deleteById ejecuta el UPDATE ... SET estatus = 0 de @SQLDelete
    public void eliminar(Integer id) { climaRepo.deleteById(id); }

    public int getUmbralLluvia() { return umbralLluvia; }
    public int getUmbralViento() { return umbralViento; }
    public String getCiudadPredeterminada() { return ciudadPredeterminada; }

    // ---------- Métodos de apoyo ----------

    // Días del evento según su agenda (lunes a viernes y los fines de semana habilitados)
    private TreeSet<LocalDate> diasDelEvento(Integer idEvento) {
        return new TreeSet<>(calendarioService.diasDelEvento(agendaService.buscarPorEvento(idEvento)));
    }

    // Busca la ciudad con la API de geocodificación de Open-Meteo y regresa el primer resultado
    private Map<?, ?> buscarCiudad(String ciudad) {
        URI uri = UriComponentsBuilder.fromUriString(urlGeocodificacion)
                .queryParam("name", ciudad)
                .queryParam("count", 1)
                .queryParam("language", "es")
                .encode().build().toUri();
        Map<?, ?> respuesta = llamarApi(uri);
        List<?> resultados = (List<?>) respuesta.get("results");
        if (resultados == null || resultados.isEmpty()) {
            throw new IllegalStateException("No se encontró la ciudad \"" + ciudad + "\"");
        }
        return (Map<?, ?>) resultados.get(0);
    }

    // Hace la petición GET y convierte el JSON de respuesta en un Map
    private Map<?, ?> llamarApi(URI uri) {
        try {
            Map<?, ?> respuesta = http.get().uri(uri).retrieve().body(Map.class);
            if (respuesta == null) throw new IllegalStateException("La API del clima no regresó datos");
            return respuesta;
        } catch (RestClientException e) {
            throw new IllegalStateException("No se pudo conectar con el servicio del clima (Open-Meteo). "
                    + "Revisa tu conexión a internet e intenta de nuevo");
        }
    }

    // Primer valor de una lista del bloque "daily" (se pidió un solo día)
    private Double primero(Map<?, ?> diario, String campo) {
        Object lista = diario.get(campo);
        if (lista instanceof List<?> l && !l.isEmpty() && l.get(0) != null) return numero(l.get(0));
        return null;
    }

    private double numero(Object o) { return ((Number) o).doubleValue(); }

    private String texto(Object o) { return o != null ? o.toString() : ""; }

    // Traduce el código del clima (estándar WMO que usa Open-Meteo) a texto en español
    private String describir(Integer codigo) {
        if (codigo == null) return "Sin dato";
        return switch (codigo) {
            case 0 -> "Despejado";
            case 1 -> "Mayormente despejado";
            case 2 -> "Parcialmente nublado";
            case 3 -> "Nublado";
            case 45, 48 -> "Niebla";
            case 51, 53, 55 -> "Llovizna";
            case 56, 57 -> "Llovizna helada";
            case 61 -> "Lluvia ligera";
            case 63 -> "Lluvia moderada";
            case 65 -> "Lluvia fuerte";
            case 66, 67 -> "Lluvia helada";
            case 71, 73, 75, 77 -> "Nieve";
            case 80 -> "Chubascos ligeros";
            case 81 -> "Chubascos moderados";
            case 82 -> "Chubascos fuertes";
            case 85, 86 -> "Chubascos de nieve";
            case 95 -> "Tormenta eléctrica";
            case 96, 99 -> "Tormenta con granizo";
            default -> "Código " + codigo;
        };
    }
}
