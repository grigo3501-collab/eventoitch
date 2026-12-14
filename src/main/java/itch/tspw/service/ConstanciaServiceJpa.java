package itch.tspw.service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.lowagie.text.Chunk;
import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.PdfContentByte;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import itch.tspw.dto.FilaElegibilidad;
import itch.tspw.dto.ResultadoConstancias;
import itch.tspw.model.Asistencia;
import itch.tspw.model.Constancia;
import itch.tspw.model.EstadoEvento;
import itch.tspw.model.EstadoInscripcion;
import itch.tspw.model.Evento;
import itch.tspw.model.Inscripcion;
import itch.tspw.model.PlantillaConstancia;
import itch.tspw.model.Usuario;
import itch.tspw.repository.ConstanciaRepository;
import itch.tspw.util.Fechas;

@Service
public class ConstanciaServiceJpa implements IConstanciaService {

    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter FECHA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    @Autowired
    private ConstanciaRepository constanciaRepo;
    @Autowired
    private IEventoService eventoService;
    @Autowired
    private IInscripcionService inscripcionService;
    @Autowired
    private IAsistenciaService asistenciaService;
    @Autowired
    private IAgendaService agendaService;
    @Autowired
    private INotificacionService notificacionService;
    @Autowired
    private ICalendarioService calendarioService;   // días del evento (lunes a viernes o excepciones)

    // % mínimo GENERAL (solo se usa si el evento no tiene su propio %); se cambia en application.properties
    @Value("${eventoitch.constancia.asistencia-minima:80}")
    private int asistenciaMinima;
    // Nombre de la institución que aparece en la constancia
    @Value("${eventoitch.institucion:Instituto Tecnológico de Chilpancingo}")
    private String institucion;
    @Value("${eventoitch.ciudad-constancia:Chilpancingo, Gro.}")
    private String ciudadConstancia;

    public List<Constancia> buscarTodas() { return constanciaRepo.findAllByOrderByFechaEmisionDesc(); }

    public List<Constancia> buscar(Integer idEvento, String nombre) {
        if (idEvento != null) return constanciaRepo.findByEvento_IdEventoOrderByUsuario_NombreAsc(idEvento);
        if (nombre != null && !nombre.isBlank())
            return constanciaRepo.findByUsuario_NombreContainingIgnoreCaseOrUsuario_ApellidosContainingIgnoreCaseOrderByFechaEmisionDesc(
                    nombre.trim(), nombre.trim());
        return buscarTodas();
    }

    public List<Constancia> buscarPorUsuario(Integer idUsuario) {
        return constanciaRepo.findByUsuario_IdUsuarioOrderByFechaEmisionDesc(idUsuario);
    }

    public Constancia buscarPorId(Integer id) { return constanciaRepo.findById(id).orElse(null); }

    public Constancia buscarPorFolio(String folio) {
        return (folio == null || folio.isBlank()) ? null : constanciaRepo.findByFolioUnico(folio.trim().toUpperCase());
    }

    public long contarPorEvento(Integer idEvento) { return constanciaRepo.countByEvento_IdEvento(idEvento); }

    public List<FilaElegibilidad> elegibilidad(Integer idEvento) {
        List<LocalDate> dias = calendarioService.diasDelEvento(agendaService.buscarPorEvento(idEvento));
        int minimo = getAsistenciaMinima(idEvento);
        List<FilaElegibilidad> filas = new ArrayList<>();
        for (Inscripcion ins : inscripcionService.buscarPorEventoYEstado(idEvento, EstadoInscripcion.INSCRITO)) {
            filas.add(new FilaElegibilidad(ins, diasAsistidos(ins, dias), dias.size(), minimo,
                    constanciaRepo.findFirstByInscripcion_IdInscripcion(ins.getIdInscripcion())));
        }
        return filas;
    }

    @Transactional
    public ResultadoConstancias generar(Integer idEvento, Integer idInscripcion, PlantillaConstancia plantilla) {
        Evento evento = (idEvento != null) ? eventoService.buscarPorId(idEvento) : null;
        if (evento == null) throw new IllegalStateException("Selecciona un evento");
        if (evento.getEstado() == EstadoEvento.CANCELADO) {
            throw new IllegalStateException("El evento está cancelado: no se generan constancias");
        }
        // Solo cuando el evento ya terminó (su último día ya pasó o es hoy)
        List<LocalDate> dias = calendarioService.diasDelEvento(agendaService.buscarPorEvento(idEvento));
        if (dias.isEmpty()) throw new IllegalStateException("El evento no tiene agenda (fechas)");
        LocalDate ultimoDia = dias.get(dias.size() - 1);
        if (ultimoDia.isAfter(LocalDate.now())) {
            throw new IllegalStateException("El evento termina el " + ultimoDia.format(FECHA)
                    + "; las constancias se generan a partir de ese día");
        }
        if (plantilla == null) plantilla = PlantillaConstancia.CLASICA;

        ResultadoConstancias resultado = new ResultadoConstancias();
        for (FilaElegibilidad fila : elegibilidad(idEvento)) {
            Inscripcion ins = fila.getInscripcion();
            if (idInscripcion != null && !idInscripcion.equals(ins.getIdInscripcion())) continue;
            if (!fila.isElegible()) { resultado.sumarNoElegible(); continue; }
            if (fila.getConstancia() != null) { resultado.sumarYaExistia(); continue; }

            // Si existía eliminada (estatus 0) se reactiva con el mismo folio; si no, se crea
            Constancia c = constanciaRepo.buscarInactivaPorInscripcion(ins.getIdInscripcion());
            if (c != null) {
                resultado.sumarReactivada();
            } else {
                c = new Constancia();
                c.setFolioUnico(generarFolio(ins));
                c.setUrlDocumentoPDF("/constancia/pdf/" + c.getFolioUnico());
                resultado.sumarNueva();
            }
            c.setEstatus(1);
            c.setInscripcion(ins);
            c.setUsuario(ins.getUsuario());
            c.setEvento(evento);
            c.setFechaEmision(LocalDateTime.now());
            c.setPlantillaUsada(plantilla);
            c.setDiasAsistidos(fila.getDiasAsistidos());
            c.setDiasEvento(fila.getDiasEvento());
            constanciaRepo.save(c);
            notificacionService.notificar(ins.getUsuario(), "Constancia disponible: " + evento.getTitulo(),
                    "Ya puedes descargar tu constancia del evento \"" + evento.getTitulo() + "\". Folio: " + c.getFolioUnico() + ".");
        }
        return resultado;
    }

    // Borrado lógico: deleteById ejecuta el UPDATE ... SET estatus = 0 de @SQLDelete
    public void eliminar(Integer id) { constanciaRepo.deleteById(id); }

    public int getAsistenciaMinima(Integer idEvento) {
        Evento e = idEvento == null ? null : eventoService.buscarPorId(idEvento);
        return (e != null && e.getPorcentajeAsistencia() != null) ? e.getPorcentajeAsistencia() : asistenciaMinima;
    }

    // Folio único: ITCH-año-idEvento-idInscripcion (Ej. ITCH-2026-0003-00012)
    private String generarFolio(Inscripcion ins) {
        return String.format("ITCH-%d-%04d-%05d", LocalDate.now().getYear(),
                ins.getEvento().getIdEvento(), ins.getIdInscripcion());
    }

    // Días distintos del evento en que el participante asistió
    private int diasAsistidos(Inscripcion ins, List<LocalDate> diasEvento) {
        Set<LocalDate> dias = asistenciaService.buscarPorInscripcion(ins.getIdInscripcion()).stream()
                .filter(a -> Boolean.TRUE.equals(a.getAsistio()))
                .map(Asistencia::getFechaHoraEntrada)
                .map(LocalDateTime::toLocalDate)
                .filter(diasEvento::contains)
                .collect(Collectors.toSet());
        return dias.size();
    }

    // ===================== PDF con OpenPDF =====================

    public byte[] generarPdf(Constancia c) {
        boolean moderna = c.getPlantillaUsada() == PlantillaConstancia.MODERNA;
        Evento ev = c.getEvento();
        // Colores: azul marino en la clásica, color de la categoría en la moderna
        Color principal = new Color(13, 42, 92);
        if (moderna && ev.getCategoria() != null && ev.getCategoria().getColorIdentificador() != null) {
            try { principal = Color.decode(ev.getCategoria().getColorIdentificador()); } catch (NumberFormatException e) { }
        }
        String letra = moderna ? FontFactory.HELVETICA : FontFactory.TIMES_ROMAN;
        String letraNegrita = moderna ? FontFactory.HELVETICA_BOLD : FontFactory.TIMES_BOLD;
        Color gris = new Color(90, 90, 90);

        ByteArrayOutputStream salida = new ByteArrayOutputStream();
        // Hoja carta horizontal
        Document doc = new Document(PageSize.LETTER.rotate(), 60, 60, 50, 40);
        try {
            PdfWriter writer = PdfWriter.getInstance(doc, salida);
            doc.addTitle("Constancia " + c.getFolioUnico());
            doc.addAuthor(institucion);
            doc.open();

            // ---- Marco o franja de color (se dibuja directo en la hoja) ----
            PdfContentByte lienzo = writer.getDirectContentUnder();
            Rectangle hoja = doc.getPageSize();
            if (moderna) {
                lienzo.setColorFill(principal);
                lienzo.rectangle(0, 0, 28, hoja.getHeight());                    // franja izquierda
                lienzo.rectangle(0, hoja.getHeight() - 14, hoja.getWidth(), 14); // línea superior
                lienzo.fill();
            } else {
                lienzo.setColorStroke(principal);
                lienzo.setLineWidth(4f);
                lienzo.rectangle(20, 20, hoja.getWidth() - 40, hoja.getHeight() - 40);
                lienzo.stroke();
                lienzo.setLineWidth(1f);
                lienzo.rectangle(28, 28, hoja.getWidth() - 56, hoja.getHeight() - 56);
                lienzo.stroke();
            }

            // ---- Encabezado ----
            agregar(doc, institucion.toUpperCase(), FontFactory.getFont(letraNegrita, 16, principal), 0);
            agregar(doc, "Sistema de Gestión de Eventos EventoITCH", FontFactory.getFont(letra, 11, gris), 18);
            agregar(doc, "CONSTANCIA", FontFactory.getFont(letraNegrita, 40, principal), 14);
            agregar(doc, "Se otorga la presente constancia a:", FontFactory.getFont(letra, 14, Color.BLACK), 8);

            // ---- Nombre del participante ----
            Usuario u = c.getUsuario();
            agregar(doc, u.getNombreCompleto(), FontFactory.getFont(letraNegrita, 28, Color.BLACK), 6);
            String datosAlumno;
            if (u.getNumeroControl() != null) {
                // Estudiante: número de control y carrera
                datosAlumno = "con número de control " + u.getNumeroControl()
                        + (u.getCarrera() != null && !u.getCarrera().isBlank() ? ", estudiante de " + u.getCarrera() : "") + ",";
            } else {
                // Docente o invitado: RFC y su tipo
                datosAlumno = (u.getRfc() != null ? "con RFC " + u.getRfc() + ", " : "")
                        + "en calidad de " + u.getRol().toLowerCase() + ",";
            }
            agregar(doc, datosAlumno, FontFactory.getFont(letra, 13, Color.BLACK), 10);

            // ---- Evento ----
            agregar(doc, "por su asistencia al evento", FontFactory.getFont(letra, 13, Color.BLACK), 4);
            agregar(doc, "“" + ev.getTitulo() + "”", FontFactory.getFont(letraNegrita, 20, principal), 8);

            List<LocalDate> dias = calendarioService.diasDelEvento(agendaService.buscarPorEvento(ev.getIdEvento()));
            StringBuilder detalle = new StringBuilder();
            if (ev.getCategoria() != null) detalle.append("de la categoría ").append(ev.getCategoria().getNombre()).append(", ");
            if (ev.getOrganizador() != null && !ev.getOrganizador().isBlank()) detalle.append("organizado por ").append(ev.getOrganizador()).append(", ");
            if (!dias.isEmpty()) detalle.append("realizado ").append(Fechas.periodo(dias.get(0), dias.get(dias.size() - 1)));
            if (ev.getEspacio() != null) detalle.append(" en ").append(ev.getEspacio().getNombre());
            detalle.append(", con una asistencia de ").append(c.getDiasAsistidos()).append(" de ").append(c.getDiasEvento())
                   .append(c.getDiasEvento() == 1 ? " día." : " días.");
            agregar(doc, detalle.toString(), FontFactory.getFont(letra, 12, Color.BLACK), 16);

            agregar(doc, ciudadConstancia + ", a " + Fechas.larga(c.getFechaEmision().toLocalDate()) + ".",
                    FontFactory.getFont(letra, 12, Color.BLACK), 34);

            // ---- Firma ----
            PdfPTable firma = new PdfPTable(1);
            firma.setWidthPercentage(35);
            PdfPCell celda = new PdfPCell();
            celda.setBorder(Rectangle.TOP);
            celda.setBorderColor(Color.BLACK);
            celda.setHorizontalAlignment(Element.ALIGN_CENTER);
            celda.setPaddingTop(4);
            Paragraph nombreFirma = new Paragraph(ev.getOrganizador() != null && !ev.getOrganizador().isBlank()
                    ? ev.getOrganizador() : "Coordinación de Eventos", FontFactory.getFont(letraNegrita, 11, Color.BLACK));
            nombreFirma.setAlignment(Element.ALIGN_CENTER);
            Paragraph cargo = new Paragraph("Organizador del evento", FontFactory.getFont(letra, 10, gris));
            cargo.setAlignment(Element.ALIGN_CENTER);
            celda.addElement(nombreFirma);
            celda.addElement(cargo);
            firma.addCell(celda);
            doc.add(firma);

            // ---- Pie: folio para verificar ----
            Paragraph pie = new Paragraph();
            pie.setSpacingBefore(18);
            pie.setAlignment(Element.ALIGN_CENTER);
            pie.add(new Chunk("Folio: ", FontFactory.getFont(letraNegrita, 9, gris)));
            pie.add(new Chunk(c.getFolioUnico(), FontFactory.getFont(FontFactory.COURIER_BOLD, 9, Color.BLACK)));
            pie.add(new Phrase("   |   Emitida el " + c.getFechaEmision().format(FECHA_HORA)
                    + "   |   Verifica su autenticidad en EventoITCH > Constancias > Verificar folio",
                    FontFactory.getFont(letra, 9, gris)));
            doc.add(pie);
        } catch (Exception e) {
            throw new IllegalStateException("No se pudo generar el PDF: " + e.getMessage());
        } finally {
            if (doc.isOpen()) doc.close();
        }
        return salida.toByteArray();
    }

    // Agrega un párrafo centrado con espacio abajo
    private void agregar(Document doc, String texto, Font fuente, float espacioDespues) {
        Paragraph p = new Paragraph(texto, fuente);
        p.setAlignment(Element.ALIGN_CENTER);
        p.setSpacingAfter(espacioDespues);
        doc.add(p);
    }
}
