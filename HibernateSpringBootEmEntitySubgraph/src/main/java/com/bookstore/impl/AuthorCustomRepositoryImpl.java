package com.bookstore.impl;

import com.bookstore.entity.Author;
import com.bookstore.entity.Author_;
import com.bookstore.entity.Book;
import com.bookstore.entity.Book_;
import jakarta.persistence.EntityGraph;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Subgraph;
import java.util.List;
import java.util.Optional;
import org.hibernate.Session;
import org.hibernate.graph.GraphSemantic;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@Transactional(readOnly = true)
public class AuthorCustomRepositoryImpl implements AuthorCustomRepository {

    @PersistenceContext
    private EntityManager em;   

    private EntityGraph<Author> authorBooksAndReviewsGraph(EntityManager em) {

        // create the root graph for Author
        EntityGraph<Author> rootGraph = em.createEntityGraph(Author.class);

        // use addElementSubgraph() for plural associations (@OneToMany / @ManyToMany)
        Subgraph<Book> bookSubgraph = rootGraph.addElementSubgraph(Author_.books);

        // add leaf attribute (or another addElementSubgraph for Book_.reviews)
        bookSubgraph.addAttributeNode(Book_.reviews);

        return rootGraph;
    }

    @Override
    public Optional<Author> findByIdWithBooksAndReviews(Long id) {
        Session session = em.unwrap(Session.class);
        Author author = session.find(authorBooksAndReviewsGraph(session), id);
        return Optional.ofNullable(author);
    }

    @Override
    public List<Author> findByGenreWithBooksAndReviews(String genre) {
        Session session = em.unwrap(Session.class);
        return session.createSelectionQuery(
                "SELECT a FROM Author a WHERE a.genre = :genre",
                Author.class)
                .setParameter("genre", genre)
                .setEntityGraph(authorBooksAndReviewsGraph(session), GraphSemantic.FETCH)
                .getResultList();
    }
}
