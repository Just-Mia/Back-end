package com.example.printershop.report;

import com.example.printershop.domain.annotation.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderDocumentController {
    private final ReportService reportService;

    @GetMapping("/{id}/invoice")
    public ResponseEntity<byte[]> invoice(@PathVariable Integer id, @CurrentUser String username, Authentication auth) {
        return PdfResponses.ok(reportService.invoice(id, username, isAdmin(auth)), "invoice-" + id + ".pdf");
    }

    @GetMapping("/{id}/confirmation")
    public ResponseEntity<byte[]> confirmation(@PathVariable Integer id, @CurrentUser String username,
                                               Authentication auth) {
        return PdfResponses.ok(reportService.confirmation(id, username, isAdmin(auth)), "confirmation-" + id + ".pdf");
    }

    private boolean isAdmin(Authentication auth) {
        return auth.getAuthorities().contains(new SimpleGrantedAuthority("ROLE_ADMIN"));
    }
}
