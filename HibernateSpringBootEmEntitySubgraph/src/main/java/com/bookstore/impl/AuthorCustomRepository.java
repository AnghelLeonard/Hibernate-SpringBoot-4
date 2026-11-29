package com.bookstore.impl;

import com.bookstore.entity.Author;
import java.util.List;
import java.util.Optional;

public interface AuthorCustomRepository {    
    
    Optional<Author> findByIdWithBooksAndReviews(Long id);
    List<Author> findByGenreWithBooksAndReviews(String genre);
}
