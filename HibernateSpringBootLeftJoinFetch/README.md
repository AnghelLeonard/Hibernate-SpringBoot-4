# Item 37: How to Left Join Entities

## Overview
A standard `JOIN FETCH` translates to an SQL `INNER JOIN`, which excludes parent entities that have no matching child records (e.g., an `Author` with zero books). Use **`LEFT JOIN FETCH`** to load all parents along with any existing lazy associations in a single `SELECT`.

## Example
```java
@Repository
@Transactional(readOnly = true)
public interface AuthorRepository extends JpaRepository<Author, Long> {
    // Returns all authors, including those with an empty books collection
    @Query("SELECT a FROM Author a LEFT JOIN FETCH a.books")
    List<Author> fetchAuthorWithBooks();
}

@Repository
@Transactional(readOnly = true)
public interface BookRepository extends JpaRepository<Book, Long> {
    // Returns all books, including those without an assigned author
    @Query("SELECT b FROM Book b LEFT JOIN FETCH b.author")
    List<Book> fetchBookWithAuthor();
}
```
