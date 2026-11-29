package com.bookstore.impl;

import com.bookstore.entity.Author;
import java.util.List;

public interface AuthorCustomRepository {
    
    List<Author> findAuthorsWithBooks();
}
