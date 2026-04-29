package com.milktea.repository;

import com.milktea.domain.ProductOptionValue;
import org.springframework.data.jpa.repository.JpaRepository;

/** 商品选项值；下单校验时按 ID 批量加载以核对归属与规格栏。 */
public interface ProductOptionValueRepository extends JpaRepository<ProductOptionValue, Long> {
}
