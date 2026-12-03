package com.example.printershop.importer;

import com.example.printershop.domain.model.Product;
import com.example.printershop.repository.ProductRepository;
import org.springframework.batch.infrastructure.item.Chunk;
import org.springframework.batch.infrastructure.item.ItemWriter;

public class ProductImportWriter implements ItemWriter<Product> {

    private final ProductRepository productRepository;

    public ProductImportWriter(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    @Override
    public void write(Chunk<? extends Product> chunk) {
        productRepository.saveAll(chunk.getItems());
    }
}
