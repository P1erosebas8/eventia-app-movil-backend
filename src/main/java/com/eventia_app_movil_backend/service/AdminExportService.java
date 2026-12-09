package com.eventia_app_movil_backend.service;

import com.eventia_app_movil_backend.dto.AdminDashboardDTO;
import lombok.RequiredArgsConstructor;
import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.VerticalAlignment;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/**
 * Genera los reportes descargables del panel administrativo.
 *
 * La fuente de datos es exactamente la misma que alimenta /admin/dashboard
 * (AdminService), por lo que el Excel y el CSV conservan las métricas reales
 * de MySQL y no dependen de datos hardcodeados en el frontend.
 */
@Service
@RequiredArgsConstructor
public class AdminExportService {

    public static final String XLSX_CONTENT_TYPE =
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
    public static final String CSV_CONTENT_TYPE = "text/csv;charset=UTF-8";

    private static final DateTimeFormatter FILE_TIMESTAMP =
            DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");
    private static final DateTimeFormatter DISPLAY_TIMESTAMP =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final AdminService adminService;

    public ExportFile exportDashboard(String format) {
        AdminDashboardDTO metrics = adminService.getDashboardMetrics();
        String normalized = (format == null || format.isBlank())
                ? "xlsx"
                : format.trim().toLowerCase(Locale.ROOT);

        if ("csv".equals(normalized)) {
            return buildCsv(metrics);
        }
        return buildExcel(metrics);
    }

    private ExportFile buildExcel(AdminDashboardDTO metrics) {
        String timestamp = LocalDateTime.now().format(FILE_TIMESTAMP);
        String filename = "eventia_reporte_" + timestamp + ".xlsx";

        try (Workbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {

            ReportStyles styles = createStyles(workbook);

            Sheet summarySheet = workbook.createSheet("Resumen");
            writeSummarySheet(summarySheet, styles, metrics);

            Sheet eventsSheet = workbook.createSheet("Eventos");
            writeEventsSheet(eventsSheet, styles, metrics.getStockMetrics());

            workbook.write(output);
            return new ExportFile(output.toByteArray(), filename, XLSX_CONTENT_TYPE);
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo generar el archivo Excel del panel administrativo.", e);
        }
    }

    private void writeSummarySheet(Sheet sheet, ReportStyles styles, AdminDashboardDTO metrics) {
        int rowIndex = 0;

        Row title = sheet.createRow(rowIndex++);
        writeText(title, 0, "EVENTIA - REPORTE ADMINISTRATIVO", styles.title());

        Row generated = sheet.createRow(rowIndex++);
        writeText(generated, 0, "Generado: " + LocalDateTime.now().format(DISPLAY_TIMESTAMP), styles.subtitle());

        Row source = sheet.createRow(rowIndex++);
        writeText(source, 0, "Fuente: /admin/dashboard - datos reales de MySQL", styles.subtitle());

        rowIndex++;
        writeSection(sheet, rowIndex++, "MÉTRICAS GENERALES", styles);

        Row generalHeader = sheet.createRow(rowIndex++);
        writeHeader(generalHeader, 0, "Métrica", styles);
        writeHeader(generalHeader, 1, "Valor", styles);

        Row revenueRow = sheet.createRow(rowIndex++);
        writeText(revenueRow, 0, "Ingresos totales recaudados", styles.text());
        writeNumber(revenueRow, 1, metrics.getTotalRevenue() != null ? metrics.getTotalRevenue() : 0.0,
                styles.currency());

        Row ticketsRow = sheet.createRow(rowIndex++);
        writeText(ticketsRow, 0, "Tickets vendidos", styles.text());
        writeNumber(ticketsRow, 1, metrics.getTotalTicketsSold() != null ? metrics.getTotalTicketsSold() : 0,
                styles.integer());

        Row activeEventsRow = sheet.createRow(rowIndex++);
        int activeEvents = metrics.getStockMetrics() != null ? metrics.getStockMetrics().size() : 0;
        writeText(activeEventsRow, 0, "Eventos activos", styles.text());
        writeNumber(activeEventsRow, 1, activeEvents, styles.integer());

        rowIndex++;
        writeSection(sheet, rowIndex++, "VENTAS POR CATEGORÍA DE ENTRADA", styles);

        Row categoryHeader = sheet.createRow(rowIndex++);
        writeHeader(categoryHeader, 0, "Categoría", styles);
        writeHeader(categoryHeader, 1, "Tickets vendidos", styles);
        writeHeader(categoryHeader, 2, "Ingresos (PEN)", styles);

        String[][] categories = {
                {"General", "general"},
                {"VIP", "vip"},
                {"VIP+", "vipPlus"}
        };
        for (String[] category : categories) {
            Row categoryRow = sheet.createRow(rowIndex++);
            writeText(categoryRow, 0, category[0], styles.text());
            writeNumber(categoryRow, 1, intValueOrZero(metrics.getSalesByCategory(), category[1]), styles.integer());
            writeNumber(categoryRow, 2, doubleValueOrZero(metrics.getRevenueByCategory(), category[1]), styles.currency());
        }

        List<AdminDashboardDTO.PopularEventDTO> popularEvents =
                metrics.getPopularEvents() != null ? metrics.getPopularEvents() : List.of();
        if (!popularEvents.isEmpty()) {
            rowIndex++;
            writeSection(sheet, rowIndex++, "EVENTOS MÁS POPULARES", styles);

            Row popularHeader = sheet.createRow(rowIndex++);
            writeHeader(popularHeader, 0, "Evento", styles);
            writeHeader(popularHeader, 1, "Tickets vendidos", styles);
            writeHeader(popularHeader, 2, "Ingresos (PEN)", styles);

            for (AdminDashboardDTO.PopularEventDTO event : popularEvents) {
                Row eventRow = sheet.createRow(rowIndex++);
                writeText(eventRow, 0, event.getTitle(), styles.text());
                writeNumber(eventRow, 1, event.getTicketsSold() != null ? event.getTicketsSold() : 0, styles.integer());
                writeNumber(eventRow, 2, event.getRevenue() != null ? event.getRevenue() : 0.0, styles.currency());
            }
        }

        sheet.setColumnWidth(0, 42 * 256);
        sheet.setColumnWidth(1, 20 * 256);
        sheet.setColumnWidth(2, 20 * 256);
    }

    private void writeEventsSheet(Sheet sheet, ReportStyles styles,
                                  List<AdminDashboardDTO.EventStockMetricDTO> stockMetrics) {
        List<AdminDashboardDTO.EventStockMetricDTO> events =
                stockMetrics != null ? stockMetrics : List.of();

        String[] headers = {
                "Evento",
                "Categoría",
                "Stock inicial",
                "Stock disponible",
                "Tickets vendidos",
                "Ingresos (PEN)",
                "% Ocupación"
        };

        Row headerRow = sheet.createRow(0);
        for (int i = 0; i < headers.length; i++) {
            writeHeader(headerRow, i, headers[i], styles);
        }

        int rowIndex = 1;
        int totalInitial = 0;
        int totalAvailable = 0;
        int totalSold = 0;
        double totalRevenue = 0.0;

        for (AdminDashboardDTO.EventStockMetricDTO event : events) {
            Row row = sheet.createRow(rowIndex++);
            int initial = event.getTotalInitialStock() != null ? event.getTotalInitialStock() : 0;
            int available = event.getCurrentAvailableStock() != null ? event.getCurrentAvailableStock() : 0;
            int sold = event.getTicketsSold() != null ? event.getTicketsSold() : 0;
            double revenue = event.getRevenue() != null ? event.getRevenue() : 0.0;
            int percent = event.getPercentSold() != null ? event.getPercentSold() : 0;

            totalInitial += initial;
            totalAvailable += available;
            totalSold += sold;
            totalRevenue += revenue;

            writeText(row, 0, event.getTitle(), styles.text());
            writeText(row, 1, event.getCategory(), styles.text());
            writeNumber(row, 2, initial, styles.integer());
            writeNumber(row, 3, available, styles.integer());
            writeNumber(row, 4, sold, styles.integer());
            writeNumber(row, 5, revenue, styles.currency());
            writeNumber(row, 6, percent / 100.0, styles.percent());
        }

        Row totalRow = sheet.createRow(rowIndex);
        writeText(totalRow, 0, "TOTAL EVENTOS ACTIVOS", styles.total());
        writeText(totalRow, 1, "", styles.total());
        writeNumber(totalRow, 2, totalInitial, styles.totalInteger());
        writeNumber(totalRow, 3, totalAvailable, styles.totalInteger());
        writeNumber(totalRow, 4, totalSold, styles.totalInteger());
        writeNumber(totalRow, 5, totalRevenue, styles.totalCurrency());
        writeNumber(totalRow, 6, totalInitial > 0 ? (double) totalSold / totalInitial : 0.0, styles.totalPercent());

        if (!events.isEmpty()) {
            sheet.setAutoFilter(new CellRangeAddress(0, events.size(), 0, headers.length - 1));
        }
        sheet.createFreezePane(0, 1);

        sheet.setColumnWidth(0, 42 * 256);
        sheet.setColumnWidth(1, 24 * 256);
        sheet.setColumnWidth(2, 16 * 256);
        sheet.setColumnWidth(3, 18 * 256);
        sheet.setColumnWidth(4, 18 * 256);
        sheet.setColumnWidth(5, 20 * 256);
        sheet.setColumnWidth(6, 16 * 256);
    }

    private ExportFile buildCsv(AdminDashboardDTO metrics) {
        String timestamp = LocalDateTime.now().format(FILE_TIMESTAMP);
        String filename = "eventia_reporte_" + timestamp + ".csv";
        StringBuilder csv = new StringBuilder();

        // BOM + hint para que Excel en español abra las columnas correctamente.
        csv.append('\uFEFF');
        csv.append("sep=;\r\n");

        appendCsvRow(csv, "EVENTIA - REPORTE ADMINISTRATIVO");
        appendCsvRow(csv, "Generado", LocalDateTime.now().format(DISPLAY_TIMESTAMP));
        appendCsvRow(csv, "Fuente", "/admin/dashboard - datos reales de MySQL");
        appendCsvRow(csv);

        appendCsvRow(csv, "MÉTRICAS GENERALES");
        appendCsvRow(csv, "Métrica", "Valor");
        appendCsvRow(csv, "Ingresos totales recaudados", csvNumber(metrics.getTotalRevenue()));
        appendCsvRow(csv, "Tickets vendidos", csvNumber(metrics.getTotalTicketsSold()));
        appendCsvRow(csv, "Eventos activos",
                metrics.getStockMetrics() != null ? metrics.getStockMetrics().size() : 0);
        appendCsvRow(csv);

        appendCsvRow(csv, "VENTAS POR CATEGORÍA DE ENTRADA");
        appendCsvRow(csv, "Categoría", "Tickets vendidos", "Ingresos (PEN)");
        appendCsvRow(csv, "General",
                csvNumber(intValueOrZero(metrics.getSalesByCategory(), "general")),
                csvNumber(doubleValueOrZero(metrics.getRevenueByCategory(), "general")));
        appendCsvRow(csv, "VIP",
                csvNumber(intValueOrZero(metrics.getSalesByCategory(), "vip")),
                csvNumber(doubleValueOrZero(metrics.getRevenueByCategory(), "vip")));
        appendCsvRow(csv, "VIP+",
                csvNumber(intValueOrZero(metrics.getSalesByCategory(), "vipPlus")),
                csvNumber(doubleValueOrZero(metrics.getRevenueByCategory(), "vipPlus")));
        appendCsvRow(csv);

        appendCsvRow(csv, "EVENTOS ACTIVOS");
        appendCsvRow(csv, "Evento", "Categoría", "Stock inicial", "Stock disponible",
                "Tickets vendidos", "Ingresos (PEN)", "% Ocupación");

        List<AdminDashboardDTO.EventStockMetricDTO> events =
                metrics.getStockMetrics() != null ? metrics.getStockMetrics() : List.of();
        for (AdminDashboardDTO.EventStockMetricDTO event : events) {
            appendCsvRow(csv,
                    event.getTitle(),
                    event.getCategory(),
                    csvNumber(event.getTotalInitialStock()),
                    csvNumber(event.getCurrentAvailableStock()),
                    csvNumber(event.getTicketsSold()),
                    csvNumber(event.getRevenue()),
                    csvPercent(event.getPercentSold()));
        }

        return new ExportFile(csv.toString().getBytes(StandardCharsets.UTF_8), filename, CSV_CONTENT_TYPE);
    }

    private ReportStyles createStyles(Workbook workbook) {
        Font titleFont = workbook.createFont();
        titleFont.setBold(true);
        titleFont.setFontHeightInPoints((short) 16);

        Font sectionFont = workbook.createFont();
        sectionFont.setBold(true);
        sectionFont.setFontHeightInPoints((short) 12);

        Font headerFont = workbook.createFont();
        headerFont.setBold(true);
        headerFont.setColor(IndexedColors.WHITE.getIndex());

        Font totalFont = workbook.createFont();
        totalFont.setBold(true);

        CellStyle title = workbook.createCellStyle();
        title.setFont(titleFont);

        CellStyle subtitle = workbook.createCellStyle();
        subtitle.setFont(workbook.createFont());

        CellStyle section = workbook.createCellStyle();
        section.setFont(sectionFont);

        CellStyle header = workbook.createCellStyle();
        header.setFont(headerFont);
        header.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());
        header.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        header.setAlignment(HorizontalAlignment.CENTER);
        header.setVerticalAlignment(VerticalAlignment.CENTER);
        setBorders(header);

        CellStyle text = workbook.createCellStyle();
        setBorders(text);

        CellStyle integer = workbook.createCellStyle();
        integer.setDataFormat(workbook.createDataFormat().getFormat("#,##0"));
        setBorders(integer);

        CellStyle currency = workbook.createCellStyle();
        currency.setDataFormat(workbook.createDataFormat().getFormat("\"S/ \"#,##0.00"));
        setBorders(currency);

        CellStyle percent = workbook.createCellStyle();
        percent.setDataFormat(workbook.createDataFormat().getFormat("0.0%"));
        setBorders(percent);

        CellStyle total = workbook.createCellStyle();
        total.setFont(totalFont);
        total.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
        total.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        setBorders(total);

        CellStyle totalInteger = workbook.createCellStyle();
        totalInteger.cloneStyleFrom(total);
        totalInteger.setDataFormat(workbook.createDataFormat().getFormat("#,##0"));

        CellStyle totalCurrency = workbook.createCellStyle();
        totalCurrency.cloneStyleFrom(total);
        totalCurrency.setDataFormat(workbook.createDataFormat().getFormat("\"S/ \"#,##0.00"));

        CellStyle totalPercent = workbook.createCellStyle();
        totalPercent.cloneStyleFrom(total);
        totalPercent.setDataFormat(workbook.createDataFormat().getFormat("0.0%"));

        return new ReportStyles(title, subtitle, section, header, text, integer,
                currency, percent, total, totalInteger, totalCurrency, totalPercent);
    }

    private void writeSection(Sheet sheet, int rowIndex, String label, ReportStyles styles) {
        Row row = sheet.createRow(rowIndex);
        writeText(row, 0, label, styles.section());
    }

    private void writeHeader(Row row, int column, String value, ReportStyles styles) {
        Cell cell = row.createCell(column);
        cell.setCellValue(value);
        cell.setCellStyle(styles.header());
    }

    private void writeText(Row row, int column, String value, CellStyle style) {
        Cell cell = row.createCell(column);
        cell.setCellValue(value != null ? value : "");
        cell.setCellStyle(style);
    }

    private void writeNumber(Row row, int column, Number value, CellStyle style) {
        Cell cell = row.createCell(column);
        if (value != null) {
            cell.setCellValue(value.doubleValue());
        }
        cell.setCellStyle(style);
    }

    private void setBorders(CellStyle style) {
        style.setBorderBottom(BorderStyle.THIN);
        style.setBorderTop(BorderStyle.THIN);
        style.setBorderLeft(BorderStyle.THIN);
        style.setBorderRight(BorderStyle.THIN);
        style.setBottomBorderColor(IndexedColors.GREY_25_PERCENT.getIndex());
        style.setTopBorderColor(IndexedColors.GREY_25_PERCENT.getIndex());
        style.setLeftBorderColor(IndexedColors.GREY_25_PERCENT.getIndex());
        style.setRightBorderColor(IndexedColors.GREY_25_PERCENT.getIndex());
    }

    private int intValueOrZero(java.util.Map<String, Integer> values, String key) {
        Integer value = values != null ? values.get(key) : null;
        return value != null ? value : 0;
    }

    private double doubleValueOrZero(java.util.Map<String, Double> values, String key) {
        Double value = values != null ? values.get(key) : null;
        return value != null ? value : 0.0;
    }

    private String csvNumber(Number value) {
        if (value == null) {
            return "0";
        }
        if (value instanceof Double || value instanceof Float) {
            return String.format(Locale.ROOT, "%.2f", value.doubleValue());
        }
        return String.valueOf(value.longValue());
    }

    private String csvPercent(Number value) {
        int percent = value != null ? value.intValue() : 0;
        return percent + "%";
    }

    private void appendCsvRow(StringBuilder csv, Object... values) {
        for (int i = 0; i < values.length; i++) {
            if (i > 0) {
                csv.append(';');
            }
            csv.append(escapeCsv(values[i]));
        }
        csv.append("\r\n");
    }

    private String escapeCsv(Object value) {
        if (value == null) {
            return "";
        }
        String text = String.valueOf(value);
        if (text.contains(";") || text.contains("\"") || text.contains("\n") || text.contains("\r")) {
            return "\"" + text.replace("\"", "\"\"") + "\"";
        }
        return text;
    }

    public record ExportFile(byte[] content, String filename, String contentType) {
    }

    private record ReportStyles(
            CellStyle title,
            CellStyle subtitle,
            CellStyle section,
            CellStyle header,
            CellStyle text,
            CellStyle integer,
            CellStyle currency,
            CellStyle percent,
            CellStyle total,
            CellStyle totalInteger,
            CellStyle totalCurrency,
            CellStyle totalPercent
    ) {
    }
}
