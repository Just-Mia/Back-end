package com.example.printershop.report;

import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/reports")
@RequiredArgsConstructor
public class AdminReportController {
    private final ReportService reportService;

    @GetMapping("/orders.pdf")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<byte[]> ordersPdf() {
        return PdfResponses.ok(reportService.ordersPdf(), "orders.pdf");
    }

    @GetMapping("/orders.csv")
    @PreAuthorize("hasRole('ADMIN')")
    public void ordersCsv(HttpServletResponse response) {
        reportService.ordersCsv(() -> {
            response.setContentType("text/csv;charset=UTF-8");
            response.setHeader(HttpHeaders.CONTENT_DISPOSITION,
                    ContentDisposition.attachment().filename("orders.csv").build().toString());
            return response.getOutputStream();
        });
    }
}
