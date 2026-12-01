package com.bookstore.service;

import com.bookstore.repository.AuthorRepository;
import com.bookstore.entity.Author;
import com.bookstore.entity.Book;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class BookstoreService {

    private final AuthorRepository authorRepository;  

    public BookstoreService(AuthorRepository authorRepository) {

        this.authorRepository = authorRepository;        
    }

    public Author fetchAuthorAndBooks(String name) {

        return authorRepository.authorAndBooks(name);
    }

    public void updateBooksOfAuthor(Author detachedAuthor) {

        List<Book> detachedBooks = detachedAuthor.getBooks();

        System.out.println("--- Update detached books ---");
        detachedBooks.get(0).setTitle("A History of Ancient Rome");
        detachedBooks.remove(1);

        Book book = new Book();
        book.setId(5L);
        book.setTitle("History In 100 Minutes");
        book.setIsbn("005-JN");
        detachedBooks.add(book);

        System.out.println("Detached books after update: " + detachedBooks);
        
        System.out.println("--- Save detached books via author ---");
        
        authorRepository.save(detachedAuthor);
    }
}
