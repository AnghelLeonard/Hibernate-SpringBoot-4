# Item 107: How to Implement Keyset Pagination via `ScrollPosition` and `Window`

## Overview
Spring Data's `KeysetScrollPosition` and `Window<T>` provide native, type-safe support for keyset pagination without writing manual tuple `WHERE` predicates. `KeysetScrollPosition` tracks the boundary key-value pairs of the last viewed record alongside the scrolling direction (`forward()` / `backward()` / `reverse()`).

## Core Capabilities of `KeysetScrollPosition`
* **`getKeys()`:** Returns a `Map<String, Object>` of the sorted properties and boundary values from the last known position.
* **`getDirection()` / `scrollsForward()` / `scrollsBackward()`:** Tracks traversal direction.
* **`isInitial()`:** Indicates whether the scroll session is at the start (`ScrollPosition.keyset()`).
* **`forward()` / `backward()` / `reverse()`:** Derives new cursor positions from boundary keys.

## Golden Rule for DTO Projections
* When scrolling into a DTO or Java `record` (e.g., `Window<AuthorDto>`), the DTO **must expose every property referenced in the `Sort` definition** (such as `id` and `createdAt`) so Spring Data can extract the next cursor keys.

## Implementation Example
```java
public record KeysetDto<T>(
        List<T> content, Long lastId, Instant lastCreatedAt, boolean hasNext) {}

public KeysetDto<Author> fetchNextPageOfAuthors(
        Instant lastCreatedAt, Long lastId, int size) {
    Sort sort = Sort.by(Sort.Direction.DESC, "createdAt")
            .and(Sort.by(Sort.Direction.DESC, "id"));
    Limit limit = Limit.of(size);

    ScrollPosition position = (lastCreatedAt != null && lastId != null)
            ? ScrollPosition.forward(Map.of("createdAt", lastCreatedAt, "id", lastId))
            : ScrollPosition.keyset();

    Window<Author> window = authorRepository.findBy(position, sort, limit);

    Long nextLastId = null;
    Instant nextLastCreatedAt = null;
    if (window.hasNext() && !window.isEmpty()) {
        KeysetScrollPosition ksp =
                (KeysetScrollPosition) window.positionAt(window.size() - 1);
        nextLastCreatedAt = (Instant) ksp.getKeys().get("createdAt");
        nextLastId = (Long) ksp.getKeys().get("id");
    }

    return new KeysetDto<>(
            window.getContent(), nextLastId, nextLastCreatedAt, window.hasNext());
}
```
