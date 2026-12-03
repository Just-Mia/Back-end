package com.example.printershop.repository;

import com.example.printershop.domain.model.Product;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;



public interface ProductRepository extends JpaRepository<Product, Integer> {

    Optional<Product> findFirstByNameIgnoreCaseOrderById(String name);
}
