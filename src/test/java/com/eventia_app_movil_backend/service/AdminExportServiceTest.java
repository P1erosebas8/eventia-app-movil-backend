package com.eventia_app_movil_backend.service;

import com.eventia_app_movil_backend.dto.AdminDashboardDTO;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AdminExportServiceTest {

    @Test
    void exportsExcelWithTheSameMetricsAsDashboard() throws Exception {
        AdminService adminService = mock(AdminService.class);
        when(adminService.getDashboardMetrics()).thenReturn(metrics());
        AdminExportService exportService = new AdminExportService(adminService);

        AdminExportService.ExportFile file = exportService.exportDashboard("xlsx");

        assertEquals(AdminExportService.XLSX_CONTENT_TYPE, file.contentType());
        assertTrue(file.filename().endsWith(".xlsx"));

        try (Workbook workbook = new XSSFWorkbook(new ByteArrayInputStream(file.content()))) {
            Sheet summary = workbook.getSheet("Resumen");
            assertEquals("Ingresos totales recaudados", summary.getRow(6).getCell(0).getStringCellValue());
            assertEquals(1450.50, summary.getRow(6).getCell(1).getNumericCellValue(), 0.001);
            assertEquals(7, summary.getRow(7).getCell(1).getNumericCellValue(), 0.001);

            Sheet events = workbook.getSheet("Eventos");
            Row firstEvent = events.getRow(1);
            assertEquals("Concierto Real", firstEvent.getCell(0).getStringCellValue());
            assertEquals("Música", firstEvent.getCell(1).getStringCellValue());
            assertEquals(10, firstEvent.getCell(2).getNumericCellValue(), 0.001);
            assertEquals(6, firstEvent.getCell(3).getNumericCellValue(), 0.001);
            assertEquals(4, firstEvent.getCell(4).getNumericCellValue(), 0.001);
            assertEquals(400.0, firstEvent.getCell(5).getNumericCellValue(), 0.001);
            assertEquals(0.4, firstEvent.getCell(6).getNumericCellValue(), 0.001);
        }
    }

    @Test
    void exportsCsvFallbackWithTheSameDashboardData() {
        AdminService adminService = mock(AdminService.class);
        when(adminService.getDashboardMetrics()).thenReturn(metrics());
        AdminExportService exportService = new AdminExportService(adminService);

        AdminExportService.ExportFile file = exportService.exportDashboard("csv");
        String csv = new String(file.content(), StandardCharsets.UTF_8);

        assertEquals(AdminExportService.CSV_CONTENT_TYPE, file.contentType());
        assertTrue(file.filename().endsWith(".csv"));
        assertTrue(csv.contains("Ingresos totales recaudados;1450.50"));
        assertTrue(csv.contains("General;4;400.00"));
        assertTrue(csv.contains("Concierto Real;Música;10;6;4;400.00;40%"));
    }

    private AdminDashboardDTO metrics() {
        return AdminDashboardDTO.builder()
                .totalRevenue(1450.50)
                .totalTicketsSold(7)
                .salesByCategory(Map.of("general", 4, "vip", 2, "vipPlus", 1))
                .revenueByCategory(Map.of("general", 400.0, "vip", 500.5, "vipPlus", 550.0))
                .popularEvents(List.of(
                        AdminDashboardDTO.PopularEventDTO.builder()
                                .id("1")
                                .title("Concierto Real")
                                .ticketsSold(4)
                                .revenue(400.0)
                                .build()
                ))
                .stockMetrics(List.of(
                        AdminDashboardDTO.EventStockMetricDTO.builder()
                                .id("1")
                                .title("Concierto Real")
                                .category("Música")
                                .totalInitialStock(10)
                                .currentAvailableStock(6)
                                .ticketsSold(4)
                                .percentSold(40)
                                .revenue(400.0)
                                .build()
                ))
                .build();
    }
}
