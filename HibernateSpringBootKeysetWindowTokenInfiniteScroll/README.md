# Item 108: How to Implement Infinite Scrolling via Keyset Pagination

## Overview
Infinite scrolling ("swiping up" on mobile and web feeds) loads continuous chunks of data as the user reaches the bottom of the viewport. Combining keyset pagination with `Slice<T>` or `Window<T>` avoids expensive `COUNT(*)` queries and prevents duplicate or skipped items when new content arrives.

## Backend Approaches
1. **`Slice<T>` with Keyset Queries:** Uses `PageRequest.of(0, size)` alongside `(createdAt, id) < (:ltime, :lid)` to fetch `size + 1` rows and populate `hasNext()`.
2. **`Window<T>` + `KeysetScrollPosition`:** Delegates cursor predicate generation to Spring Data's fluent/derived scrolling API.

## Backend Repository (`Slice<T>`)
```java
@Query("""
        SELECT a FROM Author a
        WHERE (a.createdAt, a.id) < (:ltime, :lid)
        ORDER BY a.createdAt DESC, a.id DESC
        """)
Slice<AuthorDto> fetchNextPage(
        @Param("ltime") Instant ltime, @Param("lid") Long lid, Pageable pageable);
```

## Frontend Integration (`fetch()`)
* Initialize `lastId` and `lastTime` to `null` (not empty strings) so the initial request omits cursor parameters, and guard against empty or partial final pages (`data.content.length > 0`).

```javascript
let isLast = false;
let lastId = null;
let lastTime = null;
const size = 10;

async function getNextBatch() {
    if (isLast) return;

    const params = new URLSearchParams({ size });
    if (lastTime !== null && lastId !== null) {
        params.append("lastTime", lastTime);
        params.append("lastId", lastId);
    }

    const response = await fetch(`/authors?${params.toString()}`);
    const data = await response.json();

    if (data.content.length > 0) {
        const lastItem = data.content[data.content.length - 1];
        lastId = lastItem.id;
        lastTime = lastItem.createdAt;
        addDataToDOM(data.content);
    }
    isLast = data.last;
}
```
