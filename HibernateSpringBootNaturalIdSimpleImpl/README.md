# Item 81: How to Use Hibernate-Specific `@NaturalId` in Spring Style

## What is a `@NaturalId`?
A `@NaturalId` marks a unique business key (like a book's `isbn` or a user's `email`) alongside your regular surrogate primary key (`id`). Using natural IDs in public URLs (e.g., `/books?isbn=001-AR`) also protects your API from ID enumeration attacks compared to exposing sequential primary keys (`1, 2, 3...`).

```java
@Entity
public class Book implements Serializable {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String title;

    @NaturalId(mutable = false)
    @Column(nullable = false, updatable = false, unique = true, length = 50)
    private String isbn;

    // Implement equals() and hashCode() using isbn
}
```

## Building a Spring Data Repository for Natural IDs
Starting with Hibernate 7.3 / JPA 3.2, you can load entities by natural ID using `EntityManager.find(..., KeyType.NATURAL)`. Wrap this cleanly in a custom Spring Data base repository:

### 1. Define the Repository Interface
```java
@NoRepositoryBean
public interface NaturalIdRepository<T, ID extends Serializable> extends JpaRepository<T, ID> {
    Optional<T> findBySimpleNaturalId(Object naturalId);
    Optional<T> findByNaturalId(Map<String, Object> naturalIds);
}
```

### 2. Implement the Base Class & Enable It
```java
@Transactional(readOnly = true)
public class NaturalIdRepositoryImpl<T, ID extends Serializable>
        extends SimpleJpaRepository<T, ID> implements NaturalIdRepository<T, ID> {

    private final EntityManager entityManager;

    public NaturalIdRepositoryImpl(JpaEntityInformation<T, ?> entityInformation, EntityManager entityManager) {
        super(entityInformation, entityManager);
        this.entityManager = entityManager;
    }

    @Override
    public Optional<T> findBySimpleNaturalId(Object naturalId) {
        return Optional.ofNullable(entityManager.find(getDomainClass(), naturalId, KeyType.NATURAL));
    }

    @Override
    public Optional<T> findByNaturalId(Map<String, Object> naturalIds) {
        return Optional.ofNullable(entityManager.find(getDomainClass(), naturalIds, KeyType.NATURAL));
    }
}
```

Register it on your main Spring Boot class:
```java
@SpringBootApplication
@EnableJpaRepositories(repositoryBaseClass = NaturalIdRepositoryImpl.class)
public class MainApplication { }
```

## Usage
Now any repository extending `NaturalIdRepository` can query by single or compound natural IDs:
```java
// Single @NaturalId
Optional<Book> book = bookRepository.findBySimpleNaturalId("001-AR");

// Compound @NaturalId (multiple @NaturalId fields)
Map<String, Object> ids = Map.of("isbn", "001-AR", "sku", 1L);
Optional<Book> compoundBook = bookRepository.findByNaturalId(ids);
```
