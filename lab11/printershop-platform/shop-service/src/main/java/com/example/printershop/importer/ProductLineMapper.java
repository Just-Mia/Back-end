package com.example.printershop.importer;

import org.springframework.batch.infrastructure.item.file.LineMapper;
import org.springframework.batch.infrastructure.item.file.transform.DelimitedLineTokenizer;
import org.springframework.batch.infrastructure.item.file.transform.FieldSet;

public class ProductLineMapper implements LineMapper<ProductCsvRow> {

    private final DelimitedLineTokenizer tokenizer = new DelimitedLineTokenizer();

    public ProductLineMapper() {
        tokenizer.setNames("name", "description");
    }

    @Override
    public ProductCsvRow mapLine(String line, int lineNumber) {
        FieldSet fields = tokenizer.tokenize(line);
        return new ProductCsvRow(lineNumber, fields.readString("name"), fields.readString("description"));
    }
}
