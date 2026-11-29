package com.bookstore.impl;

import com.bookstore.entity.Author;
import com.bookstore.entity.Author_;
import jakarta.persistence.EntityGraph;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph.EntityGraphType;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@Transactional(readOnly = true)
public class AuthorCustomRepositoryImpl implements AuthorCustomRepository {

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    public List<Author> findAuthorsWithBooks() {
        
        // build type-safe graph via Metamodel
        EntityGraph<Author> graph = entityManager.createEntityGraph(Author.class);
        graph.addAttributeNodes(Author_.books);

        // apply directly via setEntityGraph() — no string hints required
        return entityManager.createQuery("SELECT a FROM Author a", Author.class)
                //.setHint(SpecHints.HINT_SPEC_FETCH_GRAPH, graph)
                .setHint(EntityGraphType.FETCH.getKey(), graph)
                .getResultList();
    }
}
