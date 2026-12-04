# Item 60: How to Batch Plain SQL with `JdbcTemplate` Concurrently

When entity state management is unnecessary (e.g., importing raw JSON lines from a file), plain JDBC batching via `JdbcTemplate#batchUpdate()` avoids JPA Persistence Context overhead.

---

## `JdbcTemplate` Batching Implementation

Example inserting JSON lines into a PostgreSQL `jsonb` column:

```java
@Component
public class JdbcBatching {

    private static final String SQL_INSERT = "INSERT INTO lots (lot) VALUES (?::jsonb)";

    private final JdbcTemplate jdbcTemplate;

    public JdbcBatching(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void executeBatch(List<String> jsonList) {
        jdbcTemplate.batchUpdate(SQL_INSERT, new BatchPreparedStatementSetter() {
            @Override
            public void setValues(PreparedStatement pStmt, int i) throws SQLException {
                String jsonLine = jsonList.get(i);
                pStmt.setString(1, jsonLine);
            }

            @Override
            public int getBatchSize() {
                return jsonList.size();
            }
        });
    }
}
```

---

## Scaling & Native Database Alternatives

* **Chunking & Concurrency:** For large datasets (e.g., 200,000+ rows), split the input into smaller chunks (e.g., 30–100 items per batch) and execute `executeBatch()` concurrently via `CompletableFuture` or Virtual Threads (using a `Semaphore` bounded to your connection pool size) to avoid long-running transactions.
* **Database Bulk Loaders:** Before building application-level batching for millions of records, consider native database bulk-loading utilities, which bypass network and SQL-parsing overhead:
  * **PostgreSQL:** `COPY table_name FROM 'filename' WITH (FORMAT CSV);`
  * **MySQL:** `LOAD DATA INFILE`
  * **SQL Server:** `BULK INSERT` or `BCP` (Bulk Copy Program)
  * **Oracle:** `SQL*Loader` or External Tables
* **Enterprise Workflows:** For complex pipelines requiring job restarts, chunk metrics, and skip/retry logic, use **Spring Batch**.
