package com.milktea.repository;

import com.milktea.domain.ProductOptionValue;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

/** 商品选项值；下单校验时按 ID 批量加载以核对归属与规格栏。 */
public interface ProductOptionValueRepository extends JpaRepository<ProductOptionValue, Long> {

    /** 查找allidsgraph。 */
    @Query("SELECT DISTINCT v FROM ProductOptionValue v JOIN FETCH v.group g JOIN FETCH g.product p WHERE v.id IN :ids")
    List<ProductOptionValue> findAllByIdsWithGraph(@Param("ids") Collection<Long> ids);
}
