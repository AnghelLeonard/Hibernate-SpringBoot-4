package com.bookstore.repository;

import com.blazebit.persistence.CriteriaBuilder;
import com.blazebit.persistence.CriteriaBuilderFactory;
import com.bookstore.dto.BookAuthorSearchCriteria;
import com.bookstore.entity.Book;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.List;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@Transactional(readOnly = true)
public class BookAuthorSearchRepository {

    @PersistenceContext
    private EntityManager entityManager;

    private final CriteriaBuilderFactory cbf;

    public BookAuthorSearchRepository(CriteriaBuilderFactory cbf) {
        this.cbf = cbf;
    }

    public List<Book> findBooksDynamically(BookAuthorSearchCriteria criteria) {
        Instant startDate = ZonedDateTime.of(2021, 1, 1, 0, 0, 0, 0, ZoneOffset.UTC).toInstant();

        CriteriaBuilder<Book> cb = cbf.create(entityManager, Book.class, "b")
                .where("b.publicationDate").gt(startDate);

        if (criteria.titlePattern() != null && !criteria.titlePattern().isBlank()) {
            cb.where("b.title").like().value(criteria.titlePattern()).noEscape();
        }

        if (criteria.authorName() != null && !criteria.authorName().isBlank()) {
            cb.where("b.author.name").eq(criteria.authorName());
        }

        if (criteria.sortByTitle()) {
            cb.orderByAsc("b.title");
        } else {
            cb.orderByAsc("b.isbn");
        }

        return cb.getResultList();
    }
}
