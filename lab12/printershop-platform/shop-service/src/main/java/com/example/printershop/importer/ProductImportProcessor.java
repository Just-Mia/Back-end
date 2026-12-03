package com.example.printershop.importer;

import com.example.printershop.domain.model.Product;
import com.example.printershop.repository.ProductRepository;
import org.springframework.batch.infrastructure.item.ItemProcessor;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

public class ProductImportProcessor implements ItemProcessor<ProductCsvRow, Product> {

    private static final int NAME_MAX = 255;
    private static final int DESCRIPTION_MAX = 1000;

    private final ProductRepository productRepository;
    private final Map<String, Integer> firstLineByName = new HashMap<>();

    public ProductImportProcessor(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    @Override
    public Product process(ProductCsvRow row) {
        String name = row.name() == null ? "" : row.name().trim();
        String description = row.description() == null ? "" : row.description().trim();
        int line = row.lineNumber();

        if (name.isEmpty()) {
            throw new ImportRowException(line, "name is empty");
        }
        if (name.length() > NAME_MAX) {
            throw new ImportRowException(line, "name is longer than " + NAME_MAX);
        }
        if (description.length() > DESCRIPTION_MAX) {
            throw new ImportRowException(line, "description is longer than " + DESCRIPTION_MAX);
        }
        if (name.equalsIgnoreCase(description)) {
            throw new ImportRowException(line, "description must differ from the name");
        }

        Integer firstLine = firstLineByName.putIfAbsent(name.toLowerCase(Locale.ROOT), line);
        if (firstLine != null && firstLine != line) {
            throw new ImportRowException(line, "duplicate name, first seen on line " + firstLine);
        }

        Product existing = productRepository.findFirstByNameIgnoreCaseOrderById(name).orElse(null);
        if (existing == null) {
            Product created = new Product();
            created.setName(name);
            created.setDescription(description.isEmpty() ? null : description);
            return created;
        }

        String newDescription = description.isEmpty() ? null : description;
        if (Objects.equals(existing.getName(), name) && Objects.equals(existing.getDescription(), newDescription)) {
            return null;
        }
        existing.setName(name);
        existing.setDescription(newDescription);
        return existing;
    }
}
