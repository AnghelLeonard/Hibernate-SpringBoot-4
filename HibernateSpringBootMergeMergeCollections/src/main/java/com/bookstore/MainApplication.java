package com.bookstore;

import com.bookstore.entity.Author;
import com.bookstore.entity.Book;
import com.bookstore.service.BookstoreService;
import java.util.List;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class MainApplication {

    private final BookstoreService bookstoreService;

    public MainApplication(BookstoreService bookstoreService) {
        this.bookstoreService = bookstoreService;
    }

    public static void main(String[] args) {
        SpringApplication.run(MainApplication.class, args);
    }

    @Bean
    public ApplicationRunner init() {
        return args -> {

            System.out.println("\n------------------- Joana Nimar's Books before update --------------------");
            Author detachedAuthor = bookstoreService.fetchAuthorAndBooks("Joana Nimar");
            List<Book> detachedBooks = detachedAuthor.getBooks();

            System.out.println("Detached author: "  + detachedAuthor);
            System.out.println("Detached books: " + detachedBooks);
            
            bookstoreService.updateBooksOfAuthor(detachedAuthor);
            
            System.out.println("\n------------------- Joana Nimar's Books after update --------------------");
            Author updatedAuthor = bookstoreService.fetchAuthorAndBooks("Joana Nimar");
            List<Book> updatedBooks = updatedAuthor.getBooks();

            System.out.println("Updated author: "  + updatedAuthor);
            System.out.println("Updated books: " + updatedBooks);                        
        };
    }
}
