package com.edgareldy.springboottutorial.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.math.BigDecimal;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * JPA entity mapping the {@code products} table. Each product belongs to
 * exactly one {@link Category}, loaded lazily so fetching a product never
 * pulls its category unless the association is explicitly navigated.
 * {@code version} enables optimistic locking: Hibernate checks it on every
 * {@code UPDATE} and throws {@code ObjectOptimisticLockingFailureException}
 * if the row was modified concurrently since it was read, instead of
 * silently overwriting the other change.
 * {@code unitPrice} uses {@link BigDecimal} backed by SQL {@code NUMERIC(12,2)}
 * (see V13 migration) for exact decimal arithmetic. {@code active} allows
 * soft-deactivation of a product so it no longer appears as purchasable
 * without removing its historical order references.
 * <p>
 * Created edgar.muhamyangabo on 7/4/26
 * Author : edgar.muhamyangabo
 * Date : 7/4/26
 * Project : spring-boot-tutorial
 */
@Entity
@Table(name = "products")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id", nullable = false)
    private Category category;

    @Column(name = "product_name", nullable = false)
    private String productName;

    @Column(name = "description")
    private String description;

    @Column(name = "unit_price", nullable = false)
    private BigDecimal unitPrice;

    @Column(name = "active", nullable = false)
    @Builder.Default
    private boolean active = true;

    @Column(name = "stock", nullable = false)
    @Builder.Default
    private int stock = 0;

    @Version
    private Long version;

    /**
     * Decreases the in-memory stock count by the given quantity.
     * Prefer the repository's {@code decreaseStockIfAvailable} for
     * transactional, atomic decrement at the database level.
     */
    public void decreaseStock(int quantity) {
        this.stock -= quantity;
    }
}
