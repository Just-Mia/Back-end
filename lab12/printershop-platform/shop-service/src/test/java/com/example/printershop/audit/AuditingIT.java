package com.example.printershop.audit;

import com.example.printershop.domain.model.Product;
import com.example.printershop.repository.ProductRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest(properties = {
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.liquibase.enabled=false"
})
@Import(AuditConfig.class)
class AuditingIT {

    @Autowired
    private ProductRepository productRepository;

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    private void login(String username) {
        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(username, null, List.of()));
    }

    @Test
    @DisplayName("Без користувача createdBy та updatedBy дорівнюють system")
    void missingUserIsAuditedAsSystem() {
        Product saved = productRepository.saveAndFlush(newProduct("Scanner"));

        assertThat(saved.getCreatedBy()).isEqualTo("system");
        assertThat(saved.getUpdatedBy()).isEqualTo("system");
        assertThat(saved.getCreatedAt()).isNotNull();
        assertThat(saved.getUpdatedAt()).isNotNull();
    }

    @Test
    @DisplayName("Зміна іншим користувачем оновлює лише updatedBy")
    void updateChangesOnlyUpdatedBy() {
        login("alice");
        Product saved = productRepository.saveAndFlush(newProduct("Plotter"));

        login("bob");
        saved.setDescription("Large format");
        Product updated = productRepository.saveAndFlush(saved);

        assertThat(updated.getCreatedBy()).isEqualTo("alice");
        assertThat(updated.getUpdatedBy()).isEqualTo("bob");
    }

    private Product newProduct(String name) {
        Product product = new Product();
        product.setName(name);
        product.setDescription("Office device");
        return product;
    }
}
