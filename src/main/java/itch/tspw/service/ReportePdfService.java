package itch.tspw.service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.ColumnText;
import com.lowagie.text.pdf.PdfContentByte;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfPageEventHelper;
import com.lowagie.text.pdf.PdfWriter;
import itch.tspw.dto.FilaReporteEvento;
import itch.tspw.dto.ResumenReporte;
import itch.tspw.model.Reporte;
import itch.tspw.model.TipoReporte;

/*
 * Arma el PDF de un reporte con OpenPDF (hoja carta horizontal):
 *  - Encabezado azul con la institución, el título y el filtro.
 *  - Recuadros con los totales (eventos, inscritos, asistencia...).
 *  - Tablas: eventos, asistencia por día (reporte por evento), categorías y estados.
 *  - Pie con la fecha de generación y el número de página.
 */
@Service
public class ReportePdfService {

    @Value("${eventoitch.institucion:Instituto Tecnológico de Chilpancingo}")
    private String institucion;

    private static final Color AZUL = new Color(13, 42, 92);
    private static final Color AZUL_CLARO = new Color(232, 238, 248);
    private static final Color GRIS = new Color(100, 100, 100);
    private static final Color GRIS_LINEA = new Color(210, 214, 220);
    private static final Color RENGLON = new Color(246, 248, 251);
    private static final Color VERDE = new Color(25, 135, 84);
    private static final Color ROJO = new Color(200, 35, 51);
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter FECHA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final Font fTitulo = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18, Color.WHITE);
    private final Font fSub = FontFactory.getFont(FontFactory.HELVETICA, 10, new Color(220, 228, 240));
    private final Font fSeccion = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12, AZUL);
    private final Font fEncabezado = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8, Color.WHITE);
    private final Font fCelda = FontFactory.getFont(FontFactory.HELVETICA, 8.5f, Color.BLACK);
    private final Font fCeldaNegrita = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8.5f, Color.BLACK);
    private final Font fCifra = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16, AZUL);
    private final Font fEtiqueta = FontFactory.getFont(FontFactory.HELVETICA, 8, GRIS);

    public byte[] generarPdf(Reporte reporte, ResumenReporte r) {
        ByteArrayOutputStream salida = new ByteArrayOutputStream();
        Document doc = new Document(PageSize.LETTER.rotate(), 36, 36, 36, 46);
        PdfWriter writer = PdfWriter.getInstance(doc, salida);
        writer.setPageEvent(new PiePagina(LocalDateTime.now().format(FECHA_HORA)));
        doc.open();

        encabezado(doc, reporte, r);
        totales(doc, r);

        if (reporte.getTipoReporte() == TipoReporte.POR_EVENTO && !r.getEventos().isEmpty()) {
            datosEvento(doc, r.getEventos().get(0));
            asistenciaPorDia(doc, r.getEventos().get(0));
        } else {
            tablaEventos(doc, r);
            categoriasYEstados(doc, r);
        }
        doc.close();
        return salida.toByteArray();
    }

    // ----- Encabezado: banda azul con la institución, título y filtro -----
    private void encabezado(Document doc, Reporte reporte, ResumenReporte r) {
        PdfPTable t = new PdfPTable(1);
        t.setWidthPercentage(100);
        PdfPCell c = new PdfPCell();
        c.setBackgroundColor(AZUL);
        c.setBorder(Rectangle.NO_BORDER);
        c.setPadding(12);
        Paragraph p1 = new Paragraph(institucion.toUpperCase() + "  ·  EventoITCH", fSub);
        Paragraph p2 = new Paragraph(r.getTitulo() != null ? r.getTitulo() : "Reporte", fTitulo);
        p2.setSpacingBefore(2);
        String filtro = (r.getDescripcionFiltro() != null ? r.getDescripcionFiltro() : "")
                + "   |   Reporte #" + reporte.getIdReporte()
                + (reporte.getFechaGeneracion() != null ? "  generado el " + reporte.getFechaGeneracion().format(FECHA_HORA) : "");
        Paragraph p3 = new Paragraph(filtro, fSub);
        p3.setSpacingBefore(3);
        c.addElement(p1);
        c.addElement(p2);
        c.addElement(p3);
        t.addCell(c);
        t.setSpacingAfter(12);
        doc.add(t);
    }

    // ----- Recuadros con los totales -----
    private void totales(Document doc, ResumenReporte r) {
        Integer asis = r.getPorcentajeAsistenciaGlobal();
        Integer ocup = r.getPorcentajeOcupacionPromedio();
        String[][] datos = {
                {String.valueOf(r.getTotalEventos()), "Eventos"},
                {String.valueOf(r.getTotalInscritos()), "Inscritos"},
                {String.valueOf(r.getTotalEnEspera()), "En lista de espera"},
                {String.valueOf(r.getTotalCancelados()), "Cancelados"},
                {String.valueOf(r.getTotalAsistencias()), "Asistencias"},
                {asis == null ? "—" : asis + "%", "Asistencia global"},
                {ocup == null || ocup < 0 ? "—" : ocup + "%", "Ocupación promedio"},
                {String.valueOf(r.getTotalConstancias()), "Constancias"},
        };
        PdfPTable t = new PdfPTable(datos.length);
        t.setWidthPercentage(100);
        for (String[] d : datos) {
            PdfPCell c = new PdfPCell();
            c.setBackgroundColor(AZUL_CLARO);
            c.setBorderColor(Color.WHITE);
            c.setBorderWidth(3);
            c.setPadding(8);
            Paragraph cifra = new Paragraph(d[0], fCifra);
            cifra.setAlignment(Element.ALIGN_CENTER);
            Paragraph etiqueta = new Paragraph(d[1], fEtiqueta);
            etiqueta.setAlignment(Element.ALIGN_CENTER);
            c.addElement(cifra);
            c.addElement(etiqueta);
            t.addCell(c);
        }
        t.setSpacingAfter(14);
        doc.add(t);
    }

    // ----- Tabla de eventos (reporte general) -----
    private void tablaEventos(Document doc, ResumenReporte r) {
        seccion(doc, "Eventos");
        String[] cols = {"Evento", "Categoría", "Estado", "Fechas", "Espacio", "Cupo", "Inscritos", "Espera", "Cancel.", "Asist.", "Constancias", "Clima"};
        PdfPTable t = tabla(cols, new float[]{14, 8, 10.5f, 10, 9, 5, 7, 6, 6.5f, 8, 9, 7});
        int i = 0;
        for (FilaReporteEvento e : r.getEventos()) {
            Color fondo = (i++ % 2 == 0) ? Color.WHITE : RENGLON;
            celda(t, e.getTitulo(), fCeldaNegrita, fondo, Element.ALIGN_LEFT);
            celda(t, e.getCategoria(), fCelda, fondo, Element.ALIGN_LEFT);
            celda(t, e.getEstado(), fCelda, fondo, Element.ALIGN_CENTER);
            celda(t, fechas(e), fCelda, fondo, Element.ALIGN_CENTER);
            celda(t, e.getEspacio(), fCelda, fondo, Element.ALIGN_LEFT);
            celda(t, e.getCupoMaximo() == null ? "—" : String.valueOf(e.getCupoMaximo()), fCelda, fondo, Element.ALIGN_CENTER);
            celda(t, String.valueOf(e.getInscritos()), fCelda, fondo, Element.ALIGN_CENTER);
            celda(t, String.valueOf(e.getEnEspera()), fCelda, fondo, Element.ALIGN_CENTER);
            celda(t, String.valueOf(e.getCancelados()), fCelda, fondo, Element.ALIGN_CENTER);
            celda(t, porcentaje(e.getPorcentajeAsistencia()), fCeldaNegrita, fondo, Element.ALIGN_CENTER);
            celda(t, String.valueOf(e.getConstancias()), fCelda, fondo, Element.ALIGN_CENTER);
            celda(t, e.isEnRiesgoClima() ? "En riesgo" : "Sin riesgo",
                    FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8.5f, e.isEnRiesgoClima() ? ROJO : VERDE), fondo, Element.ALIGN_CENTER);
        }
        if (r.getEventos().isEmpty()) {
            PdfPCell c = new PdfPCell(new Phrase("No hay eventos con este filtro", fCelda));
            c.setColspan(cols.length);
            c.setHorizontalAlignment(Element.ALIGN_CENTER);
            c.setPadding(8);
            c.setBorderColor(GRIS_LINEA);
            t.addCell(c);
        }
        // Renglón de totales
        Color tot = AZUL_CLARO;
        PdfPCell c = new PdfPCell(new Phrase("TOTALES", fCeldaNegrita));
        c.setColspan(6);
        c.setBackgroundColor(tot);
        c.setPadding(5);
        c.setBorderColor(GRIS_LINEA);
        t.addCell(c);
        celda(t, String.valueOf(r.getTotalInscritos()), fCeldaNegrita, tot, Element.ALIGN_CENTER);
        celda(t, String.valueOf(r.getTotalEnEspera()), fCeldaNegrita, tot, Element.ALIGN_CENTER);
        celda(t, String.valueOf(r.getTotalCancelados()), fCeldaNegrita, tot, Element.ALIGN_CENTER);
        celda(t, porcentaje(r.getPorcentajeAsistenciaGlobal()), fCeldaNegrita, tot, Element.ALIGN_CENTER);
        celda(t, String.valueOf(r.getTotalConstancias()), fCeldaNegrita, tot, Element.ALIGN_CENTER);
        celda(t, r.getEventosEnRiesgo() + " en riesgo", fCeldaNegrita, tot, Element.ALIGN_CENTER);
        t.setSpacingAfter(14);
        doc.add(t);
    }

    // ----- Tablas de categorías y de estados, una junto a la otra -----
    private void categoriasYEstados(Document doc, ResumenReporte r) {
        PdfPTable cont = new PdfPTable(new float[]{60, 4, 36});
        cont.setWidthPercentage(100);
        cont.setKeepTogether(true);

        PdfPTable cat = tabla(new String[]{"Categoría", "Eventos", "Inscritos", "Asistencias"}, new float[]{40, 20, 20, 20});
        int i = 0;
        for (ResumenReporte.FilaCategoria fc : r.getCategorias()) {
            Color fondo = (i++ % 2 == 0) ? Color.WHITE : RENGLON;
            celda(cat, fc.getNombre(), fCeldaNegrita, fondo, Element.ALIGN_LEFT);
            celda(cat, String.valueOf(fc.getEventos()), fCelda, fondo, Element.ALIGN_CENTER);
            celda(cat, String.valueOf(fc.getInscritos()), fCelda, fondo, Element.ALIGN_CENTER);
            celda(cat, String.valueOf(fc.getAsistencias()), fCelda, fondo, Element.ALIGN_CENTER);
        }
        PdfPTable est = tabla(new String[]{"Estado del evento", "Eventos"}, new float[]{70, 30});
        i = 0;
        for (Map.Entry<String, Long> en : r.getEventosPorEstado().entrySet()) {
            Color fondo = (i++ % 2 == 0) ? Color.WHITE : RENGLON;
            celda(est, en.getKey(), fCelda, fondo, Element.ALIGN_LEFT);
            celda(est, String.valueOf(en.getValue()), fCeldaNegrita, fondo, Element.ALIGN_CENTER);
        }
        cont.addCell(contenedor("Por categoría", cat));
        PdfPCell hueco = new PdfPCell();
        hueco.setBorder(Rectangle.NO_BORDER);
        cont.addCell(hueco);
        cont.addCell(contenedor("Por estado", est));
        doc.add(cont);
    }

    // ----- Datos del evento (reporte por evento) -----
    private void datosEvento(Document doc, FilaReporteEvento e) {
        seccion(doc, "Datos del evento");
        PdfPTable t = new PdfPTable(new float[]{18, 32, 18, 32});
        t.setWidthPercentage(100);
        par(t, "Evento", e.getTitulo());
        par(t, "Categoría", e.getCategoria());
        par(t, "Estado", e.getEstado());
        par(t, "Espacio", e.getEspacio());
        par(t, "Fechas", fechas(e));
        par(t, "Días hábiles", String.valueOf(e.getDiasEvento()));
        par(t, "Cupo máximo", e.getCupoMaximo() == null ? "Sin límite" : e.getCupoMaximo() + " (ocupación " + porcentaje(e.getPorcentajeOcupacion()) + ")");
        par(t, "Clima", e.isEnRiesgoClima() ? "Con riesgo en alguna consulta" : "Sin riesgo");
        par(t, "Asistentes distintos", String.valueOf(e.getAsistentesUnicos()));
        par(t, "Asistencia promedio", porcentaje(e.getPorcentajeAsistencia()));
        t.setSpacingAfter(14);
        doc.add(t);
    }

    // ----- Asistencia día por día con una barra -----
    private void asistenciaPorDia(Document doc, FilaReporteEvento e) {
        seccion(doc, "Asistencia por día");
        PdfPTable t = tabla(new String[]{"Día", "Asistentes", "% de los inscritos", ""}, new float[]{18, 12, 14, 56});
        int i = 0;
        for (FilaReporteEvento.DiaAsistencia d : e.getAsistenciaPorDia()) {
            Color fondo = (i++ % 2 == 0) ? Color.WHITE : RENGLON;
            celda(t, d.getDiaTexto(), fCeldaNegrita, fondo, Element.ALIGN_LEFT);
            celda(t, d.getAsistentes() + " de " + e.getInscritos(), fCelda, fondo, Element.ALIGN_CENTER);
            celda(t, d.getPorcentaje() + "%", fCeldaNegrita, fondo, Element.ALIGN_CENTER);
            t.addCell(barra(d.getPorcentaje(), fondo));
        }
        if (e.getAsistenciaPorDia().isEmpty()) {
            PdfPCell c = new PdfPCell(new Phrase("El evento no tiene días en la agenda", fCelda));
            c.setColspan(4);
            c.setPadding(8);
            c.setBorderColor(GRIS_LINEA);
            t.addCell(c);
        }
        doc.add(t);
    }

    // ===== Utilidades =====
    private void seccion(Document doc, String texto) {
        Paragraph p = new Paragraph(texto, fSeccion);
        p.setSpacingAfter(5);
        doc.add(p);
    }

    private PdfPTable tabla(String[] columnas, float[] anchos) {
        PdfPTable t = new PdfPTable(anchos);
        t.setWidthPercentage(100);
        t.setHeaderRows(1);   // el encabezado se repite si la tabla pasa a otra hoja
        for (String col : columnas) {
            PdfPCell c = new PdfPCell(new Phrase(col, fEncabezado));
            c.setBackgroundColor(AZUL);
            c.setBorderColor(AZUL);
            c.setPadding(5);
            c.setHorizontalAlignment(Element.ALIGN_CENTER);
            t.addCell(c);
        }
        return t;
    }

    private void celda(PdfPTable t, String texto, Font f, Color fondo, int alineacion) {
        PdfPCell c = new PdfPCell(new Phrase(texto == null ? "" : texto, f));
        c.setBackgroundColor(fondo);
        c.setBorderColor(GRIS_LINEA);
        c.setPadding(5);
        c.setHorizontalAlignment(alineacion);
        c.setVerticalAlignment(Element.ALIGN_MIDDLE);
        t.addCell(c);
    }

    private void par(PdfPTable t, String etiqueta, String valor) {
        celda(t, etiqueta, fCeldaNegrita, AZUL_CLARO, Element.ALIGN_LEFT);
        celda(t, valor, fCelda, Color.WHITE, Element.ALIGN_LEFT);
    }

    private PdfPCell contenedor(String titulo, PdfPTable tabla) {
        PdfPCell c = new PdfPCell();
        c.setBorder(Rectangle.NO_BORDER);
        c.setPadding(0);
        Paragraph p = new Paragraph(titulo, fSeccion);
        p.setSpacingAfter(5);
        c.addElement(p);
        c.addElement(tabla);
        return c;
    }

    // Barra horizontal: parte azul = porcentaje
    private PdfPCell barra(int porcentaje, Color fondo) {
        int pct = Math.max(0, Math.min(100, porcentaje));
        PdfPTable b = new PdfPTable(pct == 0 || pct == 100 ? new float[]{1} : new float[]{pct, 100 - pct});
        b.setWidthPercentage(100);
        PdfPCell lleno = new PdfPCell(new Phrase(" ", FontFactory.getFont(FontFactory.HELVETICA, 5)));
        lleno.setBorder(Rectangle.NO_BORDER);
        lleno.setFixedHeight(9);
        lleno.setBackgroundColor(pct == 0 ? GRIS_LINEA : AZUL);
        b.addCell(lleno);
        if (pct > 0 && pct < 100) {
            PdfPCell vacio = new PdfPCell(new Phrase(" ", FontFactory.getFont(FontFactory.HELVETICA, 5)));
            vacio.setBorder(Rectangle.NO_BORDER);
            vacio.setFixedHeight(9);
            vacio.setBackgroundColor(GRIS_LINEA);
            b.addCell(vacio);
        }
        PdfPCell c = new PdfPCell(b);
        c.setBackgroundColor(fondo);
        c.setBorderColor(GRIS_LINEA);
        c.setPadding(6);
        c.setVerticalAlignment(Element.ALIGN_MIDDLE);
        return c;
    }

    private String fechas(FilaReporteEvento e) {
        if (e.getPrimerDia() == null) return "Sin agenda";
        if (e.getUltimoDia() == null || e.getUltimoDia().equals(e.getPrimerDia())) return e.getPrimerDia().format(FECHA);
        return e.getPrimerDia().format(FECHA) + " al " + e.getUltimoDia().format(FECHA);
    }

    private String porcentaje(Integer p) {
        return p == null ? "—" : p + "%";
    }

    // Pie de página: fecha de generación y número de página
    private class PiePagina extends PdfPageEventHelper {
        private final String generado;
        PiePagina(String generado) { this.generado = generado; }

        @Override
        public void onEndPage(PdfWriter writer, Document document) {
            PdfContentByte cb = writer.getDirectContent();
            float y = document.bottom() - 22;
            cb.setColorStroke(GRIS_LINEA);
            cb.setLineWidth(0.6f);
            cb.moveTo(document.left(), y + 12);
            cb.lineTo(document.right(), y + 12);
            cb.stroke();
            Font f = FontFactory.getFont(FontFactory.HELVETICA, 8, GRIS);
            ColumnText.showTextAligned(cb, Element.ALIGN_LEFT,
                    new Phrase("EventoITCH · " + institucion + " · Generado el " + generado, f), document.left(), y, 0);
            ColumnText.showTextAligned(cb, Element.ALIGN_RIGHT,
                    new Phrase("Página " + writer.getPageNumber(), f), document.right(), y, 0);
        }
    }
}
