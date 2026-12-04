# Item 57: How to Optimize Batch Inserts of Parent-Child Relationships

When cascading `PERSIST` or `ALL` across a `@OneToMany` association (e.g., `Author` and `Book`), Hibernate interleaves parent and child `INSERT` statements by default, breaking JDBC batches.

---

## The Problem: Unordered Inserts

A single JDBC batch can target **only one table at a time**. Whenever Hibernate switches target tables, it closes the current batch and starts a new one.

For **40 authors** with **5 books each** (240 total inserts) and a batch size of **15**:
* Without ordering, Hibernate executes `1 INSERT INTO author` followed by `5 INSERT INTO book` repeatedly.
* This produces **80 JDBC batches** (`40 × 2`) instead of the optimal **17 batches**.

```sql
insert into author (age, genre, name, id) values (?, ?, ?, ?)
insert into book (author_id, isbn, title, id) values (?, ?, ?, ?) -- x5
insert into author (age, genre, name, id) values (?, ?, ?, ?)
insert into book (author_id, isbn, title, id) values (?, ?, ?, ?) -- x5
```

---

## The Solution: Ordering Inserts

Enable insert ordering in `application.properties`:

```properties
spring.jpa.properties.hibernate.order_inserts=true
```

### How It Works

Hibernate groups statements by table before executing batches:

```sql
insert into author (age, genre, name, id) values (?, ?, ?, ?) -- 15 rows
insert into book (author_id, isbn, title, id) values (?, ?, ?, ?) -- 75 rows (5 batches of 15)
```

For 40 authors and 200 books with a batch size of 15:
1. First 15 authors (1 batch) + 75 books (5 batches) = **6 batches**
2. Next 15 authors (1 batch) + 75 books (5 batches) = **6 batches**
3. Remaining 10 authors (1 batch) + 50 books (4 batches) = **5 batches**
4. **Total:** **17 JDBC batches** (down from 80).
