package com.fem.firmas.service;

import com.lowagie.text.*;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Generador de documento PDF del prestamo firmado con bloque de firmas OTP (RF-17, RF-24).
 */
@Service
public class PdfPrestamoService {

    private static final Color VERDE_FEM = new Color(22, 101, 52);
    private static final Color FONDO_SUAVE = new Color(240, 249, 244);
    private static final Color BORDE_GRIS = new Color(203, 213, 225);
    private static final DateTimeFormatter FMT_FECHA = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    public byte[] generarPagarePdf(
            Map<String, Object> prestamo,
            List<Map<String, Object>> planPagos,
            Map<String, Object> firmaEmpleado,
            Map<String, Object> firmaGerente) {

        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document document = new Document(PageSize.LETTER, 36, 36, 40, 36);
            PdfWriter.getInstance(document, out);
            document.open();

            Font fontTitulo = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16, VERDE_FEM);
            Font fontSubtitulo = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11, Color.DARK_GRAY);
            Font fontSeccion = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11, VERDE_FEM);
            Font fontNormal = FontFactory.getFont(FontFactory.HELVETICA, 9.5f, Color.BLACK);
            Font fontNegrita = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9.5f, Color.BLACK);
            Font fontHeaderTabla = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9f, Color.WHITE);
            Font fontPie = FontFactory.getFont(FontFactory.HELVETICA_OBLIQUE, 8f, Color.GRAY);

            NumberFormat moneda = NumberFormat.getCurrencyInstance(new Locale("es", "CO"));

            // Encabezado
            Paragraph titulo = new Paragraph("FONDO DE EMPLEADOS FEM", fontTitulo);
            titulo.setAlignment(Element.ALIGN_CENTER);
            document.add(titulo);

            Paragraph subtitulo = new Paragraph(
                    "PAGARÉ Y CONTRATO DE CRÉDITO CON DESCUENTO POR NÓMINA — PRÉSTAMO N.° " + prestamo.get("id_prestamo"),
                    fontSubtitulo);
            subtitulo.setAlignment(Element.ALIGN_CENTER);
            subtitulo.setSpacingAfter(14);
            document.add(subtitulo);

            // Seccion 1: Datos del deudor y credito
            Paragraph secDatos = new Paragraph("1. Datos del Solicitante y Condiciones del Préstamo", fontSeccion);
            secDatos.setSpacingAfter(6);
            document.add(secDatos);

            PdfPTable tablaInfo = new PdfPTable(4);
            tablaInfo.setWidthPercentage(100);
            tablaInfo.setWidths(new float[]{22f, 28f, 22f, 28f});

            agregarCeldaEtiqueta(tablaInfo, "Empleado:", fontNegrita);
            agregarCeldaValor(tablaInfo, String.valueOf(prestamo.get("nombre_empleado")), fontNormal);
            agregarCeldaEtiqueta(tablaInfo, "Documento:", fontNegrita);
            agregarCeldaValor(tablaInfo, String.valueOf(prestamo.get("documento")), fontNormal);

            agregarCeldaEtiqueta(tablaInfo, "Cargo:", fontNegrita);
            agregarCeldaValor(tablaInfo, String.valueOf(prestamo.get("cargo_nombre")), fontNormal);
            agregarCeldaEtiqueta(tablaInfo, "Celular WhatsApp:", fontNegrita);
            agregarCeldaValor(tablaInfo, String.valueOf(prestamo.get("celular")), fontNormal);

            agregarCeldaEtiqueta(tablaInfo, "Tipo de Préstamo:", fontNegrita);
            agregarCeldaValor(tablaInfo, String.valueOf(prestamo.get("tipo_nombre")), fontNormal);
            agregarCeldaEtiqueta(tablaInfo, "Estado:", fontNegrita);
            agregarCeldaValor(tablaInfo, String.valueOf(prestamo.get("estado")).toUpperCase(), fontNormal);

            agregarCeldaEtiqueta(tablaInfo, "Monto Aprobado:", fontNegrita);
            agregarCeldaValor(tablaInfo, formatearMoneda(moneda, prestamo.get("monto")), fontNormal);
            agregarCeldaEtiqueta(tablaInfo, "Cuota Mensual Fija:", fontNegrita);
            agregarCeldaValor(tablaInfo, formatearMoneda(moneda, prestamo.get("cuota_mensual")), fontNormal);

            agregarCeldaEtiqueta(tablaInfo, "Plazo (meses):", fontNegrita);
            agregarCeldaValor(tablaInfo, String.valueOf(prestamo.get("plazo_meses")), fontNormal);
            agregarCeldaEtiqueta(tablaInfo, "Tasa Mensual (%):", fontNegrita);
            agregarCeldaValor(tablaInfo, prestamo.get("tasa") + "%", fontNormal);

            agregarCeldaEtiqueta(tablaInfo, "Fecha Solicitud:", fontNegrita);
            agregarCeldaValor(tablaInfo, String.valueOf(prestamo.get("fecha_solicitud")), fontNormal);
            agregarCeldaEtiqueta(tablaInfo, "Libranza Nómina:", fontNegrita);
            Object dn = prestamo.get("descuenta_nomina");
            boolean libranza = Boolean.TRUE.equals(dn) || (dn instanceof Number n && n.intValue() == 1);
            agregarCeldaValor(tablaInfo, libranza ? "SÍ (Descuento por nómina)" : "NO", fontNormal);

            tablaInfo.setSpacingAfter(12);
            document.add(tablaInfo);

            // Seccion 2: Plan de pagos (amortizacion)
            Paragraph secPlan = new Paragraph("2. Plan de Pagos (Tabla de Amortización - Sistema Francés)", fontSeccion);
            secPlan.setSpacingAfter(6);
            document.add(secPlan);

            PdfPTable tablaPlan = new PdfPTable(5);
            tablaPlan.setWidthPercentage(100);
            tablaPlan.setWidths(new float[]{10f, 22.5f, 22.5f, 22.5f, 22.5f});

            for (String col : List.of("Cuota", "Valor Cuota", "Abono Capital", "Interés", "Saldo")) {
                PdfPCell h = new PdfPCell(new Phrase(col, fontHeaderTabla));
                h.setBackgroundColor(VERDE_FEM);
                h.setHorizontalAlignment(Element.ALIGN_CENTER);
                h.setPadding(5);
                tablaPlan.addCell(h);
            }

            boolean par = false;
            for (Map<String, Object> fila : planPagos) {
                Color bg = par ? FONDO_SUAVE : Color.WHITE;
                par = !par;
                agregarCeldaPlan(tablaPlan, String.valueOf(fila.get("numero_cuota")), fontNormal, Element.ALIGN_CENTER, bg);
                agregarCeldaPlan(tablaPlan, formatearMoneda(moneda, fila.get("valor_cuota")), fontNormal, Element.ALIGN_RIGHT, bg);
                agregarCeldaPlan(tablaPlan, formatearMoneda(moneda, fila.get("abono_capital")), fontNormal, Element.ALIGN_RIGHT, bg);
                agregarCeldaPlan(tablaPlan, formatearMoneda(moneda, fila.get("interes")), fontNormal, Element.ALIGN_RIGHT, bg);
                agregarCeldaPlan(tablaPlan, formatearMoneda(moneda, fila.get("saldo")), fontNormal, Element.ALIGN_RIGHT, bg);
            }

            tablaPlan.setSpacingAfter(14);
            document.add(tablaPlan);

            // Seccion 3: Bloque de doble firma digital OTP (RF-24)
            Paragraph secFirmas = new Paragraph("3. Bloque de Firmas Digitales con Código OTP por WhatsApp", fontSeccion);
            secFirmas.setSpacingAfter(6);
            document.add(secFirmas);

            PdfPTable tablaFirmas = new PdfPTable(2);
            tablaFirmas.setWidthPercentage(100);
            tablaFirmas.setWidths(new float[]{50f, 50f});

            tablaFirmas.addCell(crearCeldaFirma("FIRMA DEL EMPLEADO SOLICITANTE", firmaEmpleado, fontNegrita, fontNormal));
            tablaFirmas.addCell(crearCeldaFirma("FIRMA DE LA GERENTE DEL FONDO", firmaGerente, fontNegrita, fontNormal));

            tablaFirmas.setSpacingAfter(10);
            document.add(tablaFirmas);

            Paragraph pie = new Paragraph(
                    "Documento generado digitalmente por FEM. La validez de este pagaré se respalda mediante doble verificación OTP por WhatsApp (RN-08, RF-24).",
                    fontPie);
            pie.setAlignment(Element.ALIGN_CENTER);
            document.add(pie);

            document.close();
            return out.toByteArray();
        } catch (Exception ex) {
            throw new IllegalStateException("Error al generar el PDF del préstamo: " + ex.getMessage(), ex);
        }
    }

    private PdfPCell crearCeldaFirma(String tituloRol, Map<String, Object> firma, Font fontNegrita, Font fontNormal) {
        PdfPCell cell = new PdfPCell();
        cell.setPadding(8);
        cell.setBackgroundColor(FONDO_SUAVE);
        cell.setBorderColor(VERDE_FEM);

        Paragraph p = new Paragraph();
        p.add(new Chunk(tituloRol + "\n\n", fontNegrita));
        p.add(new Chunk("Nombre: ", fontNegrita));
        p.add(new Chunk(firma.get("nombre") + "\n", fontNormal));
        p.add(new Chunk("Documento: ", fontNegrita));
        p.add(new Chunk(firma.get("documento") + "\n", fontNormal));
        p.add(new Chunk("Fecha y hora: ", fontNegrita));
        Object fechaObj = firma.get("firmado_el");
        String fechaTexto = (fechaObj instanceof LocalDateTime ldt) ? FMT_FECHA.format(ldt) : String.valueOf(fechaObj);
        p.add(new Chunk(fechaTexto + "\n", fontNormal));
        p.add(new Chunk("Código OTP usado: ", fontNegrita));
        p.add(new Chunk(String.valueOf(firma.get("codigo_otp")) + "\n", fontNormal));
        p.add(new Chunk("Estado: ", fontNegrita));
        p.add(new Chunk("FIRMADO DIGITALMENTE", fontNegrita));
        cell.addElement(p);
        return cell;
    }

    private void agregarCeldaEtiqueta(PdfPTable tabla, String texto, Font font) {
        PdfPCell cell = new PdfPCell(new Phrase(texto, font));
        cell.setBackgroundColor(FONDO_SUAVE);
        cell.setBorderColor(BORDE_GRIS);
        cell.setPadding(5);
        tabla.addCell(cell);
    }

    private void agregarCeldaValor(PdfPTable tabla, String texto, Font font) {
        PdfPCell cell = new PdfPCell(new Phrase(texto, font));
        cell.setBorderColor(BORDE_GRIS);
        cell.setPadding(5);
        tabla.addCell(cell);
    }

    private void agregarCeldaPlan(PdfPTable tabla, String texto, Font font, int align, Color bg) {
        PdfPCell cell = new PdfPCell(new Phrase(texto, font));
        cell.setBackgroundColor(bg);
        cell.setBorderColor(BORDE_GRIS);
        cell.setHorizontalAlignment(align);
        cell.setPadding(4);
        tabla.addCell(cell);
    }

    private String formatearMoneda(NumberFormat moneda, Object valor) {
        if (valor instanceof BigDecimal bd) {
            return moneda.format(bd);
        }
        return moneda.format(new BigDecimal(String.valueOf(valor)));
    }
}
