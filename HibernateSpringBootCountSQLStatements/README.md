# Item 92: How to Count and Assert SQL Statements

## What It Means
When you forget `@Transactional` on a service method, Spring Data JPA opens and closes separate transactions for every repository call. This makes your entity detached, causing Hibernate to run an extra `SELECT` when saving—and leaves your data open to race conditions. You can catch these hidden queries automatically in tests using **DataSource-Proxy** and **Hypersistence Utils**.

## Key Takeaways
* Always wrap read-then-write operations in `@Transactional`.
* Inside a `@Transactional` method, Hibernate automatically tracks changes (*dirty checking*), so calling `save()` on an already-managed entity is redundant.
* Use `SQLStatementCountValidator` in tests to assert the exact number of `SELECT`, `INSERT`, `UPDATE`, and `DELETE` queries.

## Code Examples

### 1. Service Method (Best Practice)
```java
@Service
public class BookstoreService {

    private final AuthorRepository authorRepository;

    public BookstoreService(AuthorRepository authorRepository) {
        this.authorRepository = authorRepository;
    }

    @Transactional
    public void updateAuthor() {
        Author author = authorRepository.findById(1L).orElseThrow();
        author.setGenre("History");
        // No need to call authorRepository.save(author); Hibernate dirty checking handles the UPDATE
    }
}
```

### 2. Enable Query Counting with DataSource-Proxy
```java
this.dataSource = ProxyDataSourceBuilder.create(dataSource)
    .name("DATA_SOURCE_PROXY")
    .logQueryBySlf4j(SLF4JLogLevel.INFO)
    .multiline()
    .countQuery()
    .build();
```

### 3. Assert SQL Counts in Tests
```java
SQLStatementCountValidator.reset();
bookstoreService.updateAuthor();

assertSelectCount(1);
assertUpdateCount(1);
assertInsertCount(0);
assertDeleteCount(0);
```
