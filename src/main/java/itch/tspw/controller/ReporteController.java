package itch.tspw.controller;

import java.time.LocalDate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import itch.tspw.model.Reporte;
import itch.tspw.model.TipoReporte;
import itch.tspw.service.IEventoService;
import itch.tspw.service.IReporteService;
import itch.tspw.service.ReportePdfService;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

@Controller
@RequestMapping("/reporte")
public class ReporteController {

    @Autowired
    private IReporteService reporteService;
    @Autowired
    private IEventoService eventoService;
    @Autowired
    private ReportePdfService reportePdfService;   // arma el PDF con formato (OpenPDF)

    // Historial de reportes generados (se puede filtrar por tipo)
    @GetMapping("/listarreporte")
    public String listar(@RequestParam(required = false) TipoReporte tipo, Model model) {
        model.addAttribute("reportes", reporteService.buscarPorTipo(tipo));
        model.addAttribute("tipos", TipoReporte.values());
        model.addAttribute("tipo", tipo);
        return "reporte/tablaReporte";
    }

    // Formulario (puede llegar el evento ya elegido desde el detalle del evento)
    @GetMapping("/generar")
    public String formGenerar(@RequestParam(required = false) Integer idEvento, Model model) {
        model.addAttribute("tipo", idEvento != null ? TipoReporte.POR_EVENTO : TipoReporte.GENERAL);
        model.addAttribute("idEvento", idEvento);
        cargarDatos(model);
        return "reporte/formReporte";
    }

    @PostMapping("/generar")
    public String generar(@RequestParam(required = false) TipoReporte tipo,
                          @RequestParam(required = false) Integer idEvento,
                          @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate desde,
                          @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate hasta,
                          Model model, RedirectAttributes attr) {
        try {
            Reporte r = reporteService.generar(tipo, idEvento, desde, hasta);
            attr.addFlashAttribute("msj", "Reporte generado correctamente");
            return "redirect:/reporte/detalle/" + r.getIdReporte();
        } catch (IllegalStateException e) {
            // Regresa al formulario con el error y lo que había elegido el usuario
            model.addAttribute("error", e.getMessage());
            model.addAttribute("tipo", tipo);
            model.addAttribute("idEvento", idEvento);
            model.addAttribute("desde", desde);
            model.addAttribute("hasta", hasta);
            cargarDatos(model);
            return "reporte/formReporte";
        }
    }

    // Muestra el reporte; las cifras se calculan de nuevo con los mismos filtros (datos al día)
    @GetMapping("/detalle/{id}")
    public String detalle(@PathVariable Integer id, Model model, RedirectAttributes attr) {
        Reporte r = reporteService.buscarPorId(id);
        if (r == null) {
            attr.addFlashAttribute("error", "El reporte no existe");
            return "redirect:/reporte/listarreporte";
        }
        try {
            model.addAttribute("resumen", reporteService.resumenDe(r));
        } catch (IllegalStateException e) {
            // Por ejemplo, si el evento del reporte ya se eliminó
            model.addAttribute("error", e.getMessage());
        }
        model.addAttribute("reporte", r);
        return "reporte/detalleReporte";
    }

    // Descarga el reporte en PDF con formato (encabezado, totales y tablas)
    @GetMapping("/pdf/{id}")
    public ResponseEntity<byte[]> pdf(@PathVariable Integer id) {
        Reporte r = reporteService.buscarPorId(id);
        if (r == null) return ResponseEntity.notFound().build();
        byte[] pdf = reportePdfService.generarPdf(r, reporteService.resumenDe(r));
        ContentDisposition cd = ContentDisposition.inline().filename("reporte-" + id + ".pdf").build();
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, cd.toString())
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }

    @GetMapping("/eliminar")
    public String eliminar(@RequestParam Integer id, RedirectAttributes attr) {
        reporteService.eliminar(id);
        attr.addFlashAttribute("msj", "Reporte eliminado correctamente");
        return "redirect:/reporte/listarreporte";
    }

    private void cargarDatos(Model model) {
        model.addAttribute("tipos", TipoReporte.values());
        model.addAttribute("eventos", eventoService.buscarTodos());
    }
}
