# Item 10: How to Validate that Only One Association Is Non-Null

## The Scenario
* An entity (e.g., `Review`) defines multiple `@ManyToOne` relationships (`Book`, `Article`, `Magazine`), but business rules require **exactly one** association to be non-null.

## Application-Level Validation (Bean Validation)
* Add `spring-boot-starter-validation` to the project dependencies.
* Define a custom class-level constraint annotation (`@JustOneOfMany`) and a `ConstraintValidator` that checks `Stream.of(...).filter(Objects::nonNull).count() == 1`.
* Blocks invalid transactions before Hibernate executes the SQL `INSERT`.

## Database-Level Validation (Triggers)
* Native SQL or JDBC queries bypass JPA/Hibernate Bean Validation.
* Enforce the same invariant in the database using a `BEFORE INSERT` trigger (e.g., PL/pgSQL in PostgreSQL or triggers in MySQL) that raises an exception if more than one foreign key is populated.

## Example

```java
@Entity
@JustOneOfMany
public class Review implements Serializable {
    private static final long serialVersionUID = 1L;

    @Id
    private Long id;
    private String content;

    @ManyToOne(fetch = FetchType.LAZY)
    private Book book;

    @ManyToOne(fetch = FetchType.LAZY)
    private Article article;

    @ManyToOne(fetch = FetchType.LAZY)
    private Magazine magazine;
}
```
