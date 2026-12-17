package com.ecommerce.modules.product.repository;

import com.ecommerce.modules.product.entity.ProductShare;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ProductShareRepository extends JpaRepository<ProductShare, Long> {
    long countByProductId(Long productId);
}
