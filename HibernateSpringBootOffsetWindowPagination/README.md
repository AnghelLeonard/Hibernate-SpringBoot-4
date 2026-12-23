# Item 104: How to Implement Offset Pagination via `ScrollPosition` and `Window`

## Overview
Introduced in Spring Data 3.1, `Window<T>` and `ScrollPosition` provide a unified scrolling abstraction that supports both offset-based (`OffsetScrollPosition`) and keyset-based (`KeysetScrollPosition`) traversal without triggering `COUNT(*)` queries.

## Core Abstractions
* **`Window<T>`:** Holds the current batch of results along with `hasNext()` and `positionAt(int index)` to extract the resume marker for the next request.
* **`OffsetScrollPosition`:** Uses a numeric offset (`ScrollPosition.offset(offset)`). It avoids the `COUNT(*)` overhead of `Page<T>`, though it still uses SQL `OFFSET` under the hood and experiences linear slowdown on deep pages.
* **`KeysetScrollPosition`:** Anchors to boundary field values (`ScrollPosition.keyset()` / `ScrollPosition.forward(keys)`) for index-backed traversal on large datasets.

## Supported Query Mechanisms
* **Derived Query Methods:** `Window<Author> findBy(ScrollPosition position, Sort sort, Limit limit);`
* **Specifications (Fluent API):** `JpaSpecificationExecutor` with `.scroll(position)`
* **Query by Example (QBE):** `QueryByExampleExecutor` with `.scroll(position)`
* **Querydsl:** `QuerydslPredicateExecutor` fluent scrolling API
* **Limitation:** Not supported on string-based `@Query` methods (JPQL/HQL or native SQL).

## Implementation Example
```java
public WindowDto<Author> fetchNextPageOfAuthors(Long offset, int size) {
    Sort sort = Sort.by(Sort.Direction.DESC, "id");
    Limit limit = Limit.of(size);

    ScrollPosition position = (offset != null)
            ? ScrollPosition.offset(offset)
            : ScrollPosition.offset();

    Window<Author> window = authorRepository.findBy(position, sort, limit);

    Long nextOffset = null;
    if (window.hasNext() && !window.isEmpty()) {
        OffsetScrollPosition lastPosition =
                (OffsetScrollPosition) window.positionAt(window.size() - 1);
        nextOffset = lastPosition.getOffset();
    }

    return new WindowDto<>(
            window.getContent(),
            nextOffset != null ? String.valueOf(nextOffset) : null,
            window.hasNext()
    );
}
```
