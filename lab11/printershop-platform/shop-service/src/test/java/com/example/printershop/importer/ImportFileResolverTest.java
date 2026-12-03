package com.example.printershop.importer;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpStatus;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ImportFileResolverTest {

    @TempDir
    Path directory;

    private ImportFileResolver resolver;

    @BeforeEach
    void setUp() {
        resolver = new ImportFileResolver(new ImportProperties(directory.toString(), 100, 10, "import-job"));
    }

    @Test
    @DisplayName("Файл із дозволеної директорії знаходиться")
    void resolvesFileInsideDirectory() throws IOException {
        Files.writeString(directory.resolve("products.csv"), "name,description\n");

        assertThat(resolver.resolve("products.csv")).isEqualTo(directory.resolve("products.csv").toAbsolutePath().normalize());
    }

    @ParameterizedTest
    @ValueSource(strings = {"../products.csv", "..\\products.csv", "/etc/passwd", "a/../../b.csv",
            "sub/products.csv", "products.txt", "..", ""})
    @DisplayName("Path traversal та недозволені імена відхиляються")
    void unsafeNamesAreRejected(String name) {
        assertThatThrownBy(() -> resolver.resolve(name))
                .isInstanceOfSatisfying(ImportException.class,
                        e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST));
    }

    @Test
    @DisplayName("Відсутній файл дає 404")
    void missingFileIsNotFound() {
        assertThatThrownBy(() -> resolver.resolve("missing.csv"))
                .isInstanceOfSatisfying(ImportException.class,
                        e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.NOT_FOUND));
    }

    @Test
    @DisplayName("Контрольна сума залежить від вмісту файлу")
    void checksumDependsOnContent() throws IOException {
        Path first = Files.writeString(directory.resolve("a.csv"), "one");
        Path second = Files.writeString(directory.resolve("b.csv"), "one");
        Path third = Files.writeString(directory.resolve("c.csv"), "two");

        assertThat(resolver.checksum(first)).isEqualTo(resolver.checksum(second)).isNotEqualTo(resolver.checksum(third));
    }
}
