package com.example.printershop.importer;

import com.example.printershop.domain.annotation.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/imports")
@RequiredArgsConstructor
public class ProductImportController {

    private final ProductImportService importService;

    @PostMapping("/products")
    public ResponseEntity<ImportLaunchResponse> start(@RequestParam("file") String file,
                                                      @RequestParam(defaultValue = "false") boolean force,
                                                      @CurrentUser String username) {
        long executionId = importService.start(file, force, username);
        return ResponseEntity.accepted().body(new ImportLaunchResponse(executionId));
    }

    @GetMapping("/{executionId}")
    public ImportStatus status(@PathVariable long executionId) {
        return importService.status(executionId);
    }
}
