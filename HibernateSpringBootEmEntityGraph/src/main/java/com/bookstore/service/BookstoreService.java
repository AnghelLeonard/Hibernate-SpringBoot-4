package com.bookstore.service;

import com.bookstore.repository.AuthorRepository;
import com.bookstore.entity.Author;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class BookstoreService {

    private final AuthorRepository authorRepository;

    public BookstoreService(AuthorRepository authorRepository) {
        this.authorRepository = authorRepository;
    }  
    
    public List<Author> getAuthorsWithBooks() {
        
        List<Author> authors = authorRepository.findAuthorsWithBooks();
        
        // no LazyInitializationException and no N+1 queries when accessing getBooks()
        authors.forEach(a -> System.out.println(a.getName() + " -> " + a.getBooks().size() + " books"));
        
        return authors;
    }           
}
