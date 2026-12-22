package com.meal.cart.repository;

import com.meal.cart.entity.CartItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public interface CartItemRepository extends JpaRepository<CartItem, String> {

    @Modifying
    @Transactional
    @Query("DELETE FROM CartItem ci WHERE ci.cart.id = :cartId")
    void deleteAllByCartId(@Param("cartId") String cartId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
        UPDATE CartItem ci
        SET ci.quantity = ci.quantity + 1
        WHERE ci.id = :itemId AND ci.cart.id = :cartId AND ci.quantity < :maxQuantity
    """)
    int increaseQuantity(@Param("itemId") String itemId, @Param("cartId") String cartId, @Param("maxQuantity") int maxQuantity);

    @Modifying
    @Query("""
        UPDATE CartItem ci
        SET ci.quantity = ci.quantity - 1
        WHERE ci.id = :itemId AND ci.cart.id = :cartId AND ci.quantity > 1
    """)
    int decreaseQuantity(@Param("itemId") String itemId, @Param("cartId") String cartId);

    @Modifying
    @Query("""
        DELETE FROM CartItem ci
        WHERE ci.id = :itemId AND ci.cart.id = :cartId AND ci.quantity <= 1
    """)
    int deleteIfQuantityIsOne(@Param("itemId") String itemId, @Param("cartId") String cartId);
}