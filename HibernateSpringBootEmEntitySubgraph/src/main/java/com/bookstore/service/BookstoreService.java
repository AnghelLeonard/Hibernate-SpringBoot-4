package com.bookstore.service;

import com.bookstore.repository.AuthorRepository;
import com.bookstore.entity.Author;
import com.bookstore.entity.Book;
import jakarta.persistence.EntityNotFoundException;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class BookstoreService {

    private final AuthorRepository authorRepository;

    public BookstoreService(AuthorRepository authorRepository) {
        this.authorRepository = authorRepository;
    }  
        
    public Author getAuthorWithBooksAndReviews(Long id) {
        Author author = authorRepository.findByIdWithBooksAndReviews(id)
                .orElseThrow(() -> new EntityNotFoundException("Author not found: " + id));

        // Both books and reviews are already initialized—zero extra SQL queries
        logAuthorTree(author);
        return author;
    }
    
    public List<Author> getAuthorsByGenreWithBooksAndReviews(String genre) {
        
        List<Author> authors = authorRepository.findByGenreWithBooksAndReviews(genre);

        authors.forEach(this::logAuthorTree);
        
        return authors;
    }

    private void logAuthorTree(Author author) {
        System.out.printf("Author: %s (%s)%n", author.getName(), author.getGenre());
        for (Book book : author.getBooks()) {
            System.out.printf("  Book: %s ($%d) -> %d reviews%n",
                    book.getTitle(), book.getPrice(), book.getReviews().size());
        }
    }
}
