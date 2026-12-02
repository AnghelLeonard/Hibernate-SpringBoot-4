# Item 32: How to Fetch DTOs via Hibernate Transformers

## Overview
Hibernate's `TupleTransformer` (replacing the deprecated `ResultTransformer` since Hibernate 5.2) transforms each row (`Object[] tuples, String[] aliases`) of a JPQL or native SQL query into any target DTO class or Java record.

## Mapping to Immutable DTOs / Java Records
```java
@Transactional(readOnly = true)
public List<AuthorRecord> fetchAuthors() {
    return entityManager
        .createQuery("SELECT a.name AS name, a.age AS age FROM Author a")
        .unwrap(org.hibernate.query.Query.class)
        .setTupleTransformer((tuples, aliases) ->
            new AuthorRecord((String) tuples[0], (int) tuples[1])
        )
        .getResultList();
}
```

## Mapping to Mutable DTOs (Setters)
```java
.setTupleTransformer((tuples, aliases) -> {
    AuthorDtoWithSetters dto = new AuthorDtoWithSetters();
    dto.setName((String) tuples[0]);
    dto.setAge((int) tuples[1]);
    return dto;
})
```
*(Note: For native queries, use `entityManager.createNativeQuery(...)` and unwrap `org.hibernate.query.NativeQuery.class`.)*
