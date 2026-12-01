package com.bookstore;

import com.bookstore.service.ShoppingCartService;
import com.bookstore.entity.ShoppingCart;
import java.util.List;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class MainApplication {

    private final ShoppingCartService shoppingCartService;

    public MainApplication(ShoppingCartService shoppingCartService) {
        this.shoppingCartService = shoppingCartService;
    }

    public static void main(String[] args) {
        SpringApplication.run(MainApplication.class, args);
    }

    @Bean
    public ApplicationRunner init() {
        return args -> {

            System.out.println("Fetch shopping cart ...");
            List<ShoppingCart> sc1 = shoppingCartService.allShoppingCart();
            sc1.forEach(cart
                    -> System.out.println("\nOwner: " + cart.getOwner() + " Books: " + cart.getBooks())
            );

            System.out.println("\nFetch shopping cart by price ...");
            List<ShoppingCart> sc2 = shoppingCartService.byPriceShoppingCart();
            sc2.forEach(cart
                    -> System.out.println("\nOwner: " + cart.getOwner() + " Books: " + cart.getBooks())
            );
        };
    }
}
