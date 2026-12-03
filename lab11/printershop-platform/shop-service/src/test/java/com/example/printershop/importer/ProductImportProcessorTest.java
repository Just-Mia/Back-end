package com.example.printershop.importer;

import com.example.printershop.domain.model.Product;
import com.example.printershop.repository.ProductRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProductImportProcessorTest {

    @Mock
    private ProductRepository productRepository;

    private ProductImportProcessor processor;

    @BeforeEach
    void setUp() {
        processor = new ProductImportProcessor(productRepository);
    }

    @Test
    @DisplayName("Новий запис створюється")
    void newRowCreatesProduct() {
        Product result = processor.process(new ProductCsvRow(2, " Mouse ", "Wireless"));

        assertThat(result.getId()).isNull();
        assertThat(result.getName()).isEqualTo("Mouse");
        assertThat(result.getDescription()).isEqualTo("Wireless");
    }

    @Test
    @DisplayName("Наявний запис із новим описом оновлюється")
    void changedRowUpdatesExisting() {
        Product existing = new Product(5, "Mouse", "Old");
        when(productRepository.findFirstByNameIgnoreCaseOrderById("Mouse")).thenReturn(Optional.of(existing));

        Product result = processor.process(new ProductCsvRow(2, "Mouse", "New"));

        assertThat(result).isSameAs(existing);
        assertThat(result.getDescription()).isEqualTo("New");
    }

    @Test
    @DisplayName("Незмінений запис відфільтровується")
    void unchangedRowIsFiltered() {
        when(productRepository.findFirstByNameIgnoreCaseOrderById("Mouse"))
                .thenReturn(Optional.of(new Product(5, "Mouse", "Wireless")));

        assertThat(processor.process(new ProductCsvRow(2, "Mouse", "Wireless"))).isNull();
    }

    @Test
    @DisplayName("Порожнє ім'я відхиляється з номером рядка")
    void blankNameIsRejected() {
        assertThatThrownBy(() -> processor.process(new ProductCsvRow(7, " ", "x")))
                .isInstanceOfSatisfying(ImportRowException.class,
                        e -> assertThat(e.getLineNumber()).isEqualTo(7));
    }

    @Test
    @DisplayName("Опис, що збігається з назвою, відхиляється")
    void descriptionEqualToNameIsRejected() {
        assertThatThrownBy(() -> processor.process(new ProductCsvRow(3, "Mouse", "mouse")))
                .isInstanceOf(ImportRowException.class);
    }

    @Test
    @DisplayName("Дубль імені в межах файлу відхиляється, повторна обробка того ж рядка дозволена")
    void duplicateNameInFileIsRejected() {
        processor.process(new ProductCsvRow(2, "Mouse", "A"));
        processor.process(new ProductCsvRow(2, "Mouse", "A"));

        assertThatThrownBy(() -> processor.process(new ProductCsvRow(4, "mouse", "B")))
                .isInstanceOfSatisfying(ImportRowException.class,
                        e -> assertThat(e.getLineNumber()).isEqualTo(4));
    }
}
