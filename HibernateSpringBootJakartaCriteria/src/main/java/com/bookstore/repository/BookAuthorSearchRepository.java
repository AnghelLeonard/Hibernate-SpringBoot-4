package com.bookstore.repository;

import com.bookstore.dto.BookAuthorSearchCriteria;
import com.bookstore.entity.Author;
import com.bookstore.entity.Author_;
import com.bookstore.entity.Book;
import com.bookstore.entity.Book_;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@Transactional(readOnly = true)
public class BookAuthorSearchRepository {

    @PersistenceContext
    private EntityManager entityManager;

    public List<Book> findBooksDynamically(BookAuthorSearchCriteria criteria) {
        CriteriaBuilder cb = entityManager.getCriteriaBuilder();
        CriteriaQuery<Book> cq = cb.createQuery(Book.class);
        Root<Book> book = cq.from(Book.class);

        List<Predicate> predicates = new ArrayList<>();

        // Base condition: publicationDate > 2021-01-01T00:00:00Z
        Instant startDate = ZonedDateTime.of(2021, 1, 1, 0, 0, 0, 0, ZoneOffset.UTC).toInstant();
        predicates.add(cb.greaterThan(book.get(Book_.publicationDate), startDate));

        // Optional title pattern filter
        if (criteria.titlePattern() != null && !criteria.titlePattern().isBlank()) {
            predicates.add(cb.like(book.get(Book_.title), criteria.titlePattern()));
        }

        // Optional author name filter (explicit INNER JOIN)
        if (criteria.authorName() != null && !criteria.authorName().isBlank()) {
            Join<Book, Author> author = book.join(Book_.author, JoinType.INNER);
            predicates.add(cb.equal(author.get(Author_.name), criteria.authorName()));
        }

        cq.where(predicates.toArray(new Predicate[0]));

        // Dynamic sorting
        if (criteria.sortByTitle()) {
            cq.orderBy(cb.asc(book.get(Book_.title)));
        } else {
            cq.orderBy(cb.asc(book.get(Book_.isbn)));
        }

        TypedQuery<Book> query = entityManager.createQuery(cq);
        return query.getResultList();
    }
}
