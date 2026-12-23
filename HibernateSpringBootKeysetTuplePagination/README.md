# Item 105: How to Implement Keyset Pagination

## Overview
Keyset pagination (also known as the seek method or cursor-based pagination) uses a `WHERE` filter anchored to the last seen record's sort values rather than a row offset, keeping query performance nearly constant ($O(\log N + K)$) as tables scale.

## Pros and Cons

### Pros
* **Near-Constant Performance at Scale:** Uses a B-tree index lookup ($O(\log N)$) plus a fixed page read ($O(K)$), avoiding deep-page `OFFSET` scans.
* **Stability Under Concurrent Inserts:** Anchoring to the last seen value prevents newly inserted rows at the top of a feed from shifting page boundaries and causing duplicate or skipped rows.
* **Ideal for Infinite Scroll & Feeds:** Naturally fits chronological timelines, audit logs, and streaming APIs.

### Cons
* **No Arbitrary Page Jumps:** Users cannot jump directly to "Page 42"; navigation is sequential (forward/backward).
* **Complex Multi-Column `WHERE` Clauses:** Bi-directional navigation requires flipping comparison operators (`<` vs. `>`) and sort directions.
* **Strict Index Alignment Required:** Requires a multi-column (composite) B-tree index whose column order and `ASC`/`DESC` directions match the `ORDER BY` clause to avoid expensive runtime sorts (`Sort` / `filesort`).

## Core SQL Idioms

### Idiom 1: ID-Only Keyset (Unique Sequential Primary Key)
* Separate the first-page query from subsequent-page queries instead of using `WHERE :lid IS NULL OR id < :lid` to ensure predictable index range scans.
```sql
SELECT id, name, age FROM author
WHERE id < :last_seen_id
ORDER BY id DESC
FETCH FIRST :size ROWS ONLY;
```

### Idiom 2: Composite Tuple Comparison (Non-Unique Sort Columns)
* Pair non-unique sort columns (e.g., `created_at`) with a unique tie-breaker (`id`) and create a matching composite index:
```sql
CREATE INDEX idx_author_pagination ON author (created_at DESC, id DESC);

SELECT id, name, age, created_at FROM author
WHERE (created_at, id) < (:last_created_at, :last_id)
ORDER BY created_at DESC, id DESC
FETCH FIRST :size ROWS ONLY;
```

## Edge Cases & Mitigations
* **Out-of-Order Transaction Commits:** Concurrent transactions can commit out of sequence/timestamp order, causing in-flight rows to be missed once the cursor advances.
* **Clock Skew & Late-Arriving Events:** Generate timestamps in the database (`DEFAULT CURRENT_TIMESTAMP`) to prevent multi-server clock skew.
* **Strict Completeness Workarounds:** Use a short **lookback window** (overlapping slightly behind the cursor with client deduplication) or **transaction-safe visibility bounds** using 64-bit epoch-extended `pg_current_xact_id()` (`xid8`) / `track_commit_timestamp = on` paired with `pg_snapshot_xmin(pg_current_snapshot())`.
