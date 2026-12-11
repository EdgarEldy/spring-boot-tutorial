package com.edgareldy.springboottutorial.repository;

import com.edgareldy.springboottutorial.entity.Product;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Spring Data JPA repository for {@link Product}. Extends
 * {@link JpaSpecificationExecutor} so {@code ProductServiceImpl} can build a
 * dynamic filter (name, price range, category) via
 * {@code repository.specification.ProductSpecifications} for
 * {@code GET /api/v1/products} beyond the fixed {@code categoryId} filter
 * the derived queries below already cover.
 * <p>
 * Created edgar.muhamyangabo on 7/4/26
 * Author : edgar.muhamyangabo
 * Date : 7/4/26
 * Project : spring-boot-tutorial
 */
public interface ProductRepository extends JpaRepository<Product, Long>, JpaSpecificationExecutor<Product> {

    /**
     * Overrides the base paginated find to eagerly fetch each product's
     * category, avoiding one N+1 select per row when the controller maps a
     * page of products to {@code ProductResponse}.
     */
    @EntityGraph(attributePaths = "category")
    @Override
    Page<Product> findAll(Pageable pageable);

    @EntityGraph(attributePaths = "category")
    Page<Product> findByCategoryId(Long categoryId, Pageable pageable);

    @Query("SELECT p FROM Product p JOIN FETCH p.category WHERE p.id = :id")
    Optional<Product> findByIdWithCategory(@Param("id") Long id);

    boolean existsByCategoryId(Long categoryId);

    /**
     * Atomically decrements {@code stock} by {@code quantity} for the
     * given product id, but only when the current stock is at least
     * {@code quantity}. Returns 1 when the update succeeded, 0 when
     * stock was insufficient. Must be called inside a transaction; the
     * {@code @Modifying} annotation invalidates cached entities after
     * the update so callers always see the new stock value.
     */
    @Modifying
    @Query("UPDATE Product p SET p.stock = p.stock - :quantity"
            + " WHERE p.id = :id AND p.stock >= :quantity")
    int decreaseStockIfAvailable(@Param("id") Long id, @Param("quantity") int quantity);
}
