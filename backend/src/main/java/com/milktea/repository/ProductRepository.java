package com.milktea.repository;

import com.milktea.domain.Product;
import com.milktea.domain.ProductShelfStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ProductRepository extends JpaRepository<Product, Long> {

    List<Product> findByIdInAndDeletedFalseAndShelfStatus(Collection<Long> ids, ProductShelfStatus status);

    Page<Product> findByDeletedFalseAndShelfStatus(ProductShelfStatus status, Pageable pageable);

    Optional<Product> findByIdAndDeletedFalseAndShelfStatus(Long id, ProductShelfStatus status);

    Page<Product> findByDeletedFalse(Pageable pageable);

    Optional<Product> findByIdAndDeletedFalse(Long id);
}
