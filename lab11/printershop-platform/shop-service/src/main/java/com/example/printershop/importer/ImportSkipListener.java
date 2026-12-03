package com.example.printershop.importer;

import com.example.printershop.domain.model.Product;
import lombok.extern.slf4j.Slf4j;
import org.springframework.batch.core.listener.SkipListener;
import org.springframework.batch.infrastructure.item.file.FlatFileParseException;

@Slf4j
public class ImportSkipListener implements SkipListener<ProductCsvRow, Product> {

    @Override
    public void onSkipInRead(Throwable t) {
        if (t instanceof FlatFileParseException parse) {
            log.warn("Import skipped line {}: {} (input: {})", parse.getLineNumber(), rootMessage(t), parse.getInput());
        } else {
            log.warn("Import skipped unreadable row: {}", rootMessage(t));
        }
    }

    @Override
    public void onSkipInProcess(ProductCsvRow item, Throwable t) {
        log.warn("Import skipped line {}: {}", item.lineNumber(), t.getMessage());
    }

    @Override
    public void onSkipInWrite(Product item, Throwable t) {
        log.warn("Import skipped product '{}' on write: {}", item.getName(), t.getMessage());
    }

    private String rootMessage(Throwable t) {
        Throwable root = t;
        while (root.getCause() != null) {
            root = root.getCause();
        }
        return root.getMessage();
    }
}
