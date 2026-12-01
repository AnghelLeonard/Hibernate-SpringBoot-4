package com.bookstore.repository;

import com.bookstore.entity.ShoppingCart;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@Transactional(readOnly = true)
public interface ShoppingCartRepository extends JpaRepository<ShoppingCart, Long> {  
    
    @Query(value = "SELECT p FROM ShoppingCart p JOIN FETCH p.books")
    List<ShoppingCart> fetchShoppingCart();
    
    @Query(value = "SELECT p FROM ShoppingCart p JOIN FETCH p.books b WHERE b.price > ?1")
    List<ShoppingCart> fetchShoppingCartByPrice(int price);
}

