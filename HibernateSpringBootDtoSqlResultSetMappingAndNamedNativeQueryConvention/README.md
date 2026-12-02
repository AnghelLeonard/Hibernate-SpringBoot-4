# Item 31: How to Fetch DTOs via `@SqlResultSetMapping` and `@NamedNativeQuery`

## Overview
Because native SQL queries do not support JPQL constructor expressions (`SELECT new ...`), JPA provides `@SqlResultSetMapping` paired with `@NamedNativeQuery` to map native result sets into scalars, DTOs, Java records, or entities.

## Constructor Mapping Example (DTO / Java Record)
```java
@NamedNativeQuery(
    name = "Author.fetchNameAndAge",
    query = "SELECT name, age FROM author",
    resultSetMapping = "AuthorDtoMapping"
)
@SqlResultSetMapping(
    name = "AuthorDtoMapping",
    classes = @ConstructorResult(
        targetClass = AuthorDto.class,
        columns = {
            @ColumnResult(name = "name"),
            @ColumnResult(name = "age")
        }
    )
)
@Entity
public class Author implements Serializable { ... }
```

## Spring Data Repository Integration
Match the repository method name to the `{EntityName}.{MethodName}` convention and annotate with `@NativeQuery`:
```java
@Repository
@Transactional(readOnly = true)
public interface AuthorRepository extends JpaRepository<Author, Long> {
    @NativeQuery
    List<AuthorDto> fetchNameAndAge();
}
```
