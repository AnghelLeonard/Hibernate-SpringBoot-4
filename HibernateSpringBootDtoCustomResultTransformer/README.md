# Item 33: How to Fetch DTOs via a Custom Hibernate Transformer

## Overview
When joining parent and child tables (e.g., `Author` and `Book`) in a native SQL query, flat rows contain duplicated parent data. Combining `TupleTransformer` and `ResultListTransformer` lets you deduplicate parents and assemble hierarchical DTO graphs in memory.

## Custom Transformer Implementation
```java
public class AuthorBookTransformer
        implements TupleTransformer<AuthorDto>, ResultListTransformer<AuthorDto> {

    private final Map<Long, AuthorDto> authorsDtoMap = new LinkedHashMap<>();

    @Override
    public AuthorDto transformTuple(Object[] os, String[] aliases) {
        Long authorId = ((Number) os[0]).longValue();
        AuthorDto authorDto = authorsDtoMap.computeIfAbsent(authorId, id -> {
            AuthorDto dto = new AuthorDto();
            dto.setAuthorId(id);
            dto.setName((String) os[1]);
            dto.setAge(((Number) os[2]).intValue());
            return dto;
        });

        BookDto bookDto = new BookDto();
        bookDto.setBookId(((Number) os[3]).longValue());
        bookDto.setTitle((String) os[4]);
        authorDto.addBook(bookDto);

        return authorDto;
    }

    @Override
    public List<AuthorDto> transformList(List<AuthorDto> list) {
        return new ArrayList<>(authorsDtoMap.values());
    }
}
```

## Executing the Native Query
```java
AuthorBookTransformer transformer = new AuthorBookTransformer();
List<AuthorDto> authors = entityManager
    .createNativeQuery("SELECT a.id, a.name, a.age, b.id, b.title FROM author a JOIN book b ON a.id = b.author_id")
    .unwrap(org.hibernate.query.NativeQuery.class)
    .setTupleTransformer(transformer)
    .setResultListTransformer(transformer)
    .getResultList();
```
