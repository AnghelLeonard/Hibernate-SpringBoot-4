# Item 106: How to Implement Keyset Pagination with an Opaque Base64 Token

## Overview
An opaque Base64 token serializes multi-column cursor metadata (such as `(created_at, id)`) into a single URL-safe string. Its purpose is **API abstraction**—decoupling clients from your internal sort columns and schema—rather than security or encryption.

## Security Note
* **Encoding $\neq$ Encryption:** Plain Base64 can be decoded and modified by any client. If your cursor exposes sensitive identifiers or requires tamper protection, sign the token (e.g., `HMAC-SHA256`) or use authenticated encryption (e.g., `AES-GCM`).

## Implementation Pattern

### 1. Cursor Encoder / Decoder & Response Record
```java
public class Cursor {
    public record DecodedCursor(Instant createdAt, Long id) {}

    public static String encode(Instant createdAt, Long id) { ... }
    public static DecodedCursor decode(String token) { ... }
}

public record KeysetDto<T>(List<T> content, String nextCursor, boolean hasNext) {}
```

### 2. Service Layer (`size + 1` Lookahead)
* Fetch `size + 1` rows to detect whether a next page exists without executing a `COUNT(*)` query, trim the extra element, and encode the new last item's cursor values.
```java
public KeysetDto<AuthorDto> fetchNextPageOfAuthors(String cursorToken, int size) {
    Cursor.DecodedCursor cursor = Cursor.decode(cursorToken);

    List<AuthorDto> authors = (cursor.createdAt() == null || cursor.id() == null)
            ? authorRepository.fetchFirstPage(size + 1)
            : authorRepository.fetchNextPage(cursor.createdAt(), cursor.id(), size + 1);

    boolean hasNext = authors.size() == (size + 1);
    if (hasNext) {
        authors.remove(authors.size() - 1);
    }

    String nextCursorToken = null;
    if (hasNext && !authors.isEmpty()) {
        AuthorDto lastItem = authors.get(authors.size() - 1);
        nextCursorToken = Cursor.encode(lastItem.getCreatedAt(), lastItem.getId());
    }

    return new KeysetDto<>(authors, nextCursorToken, hasNext);
}
```
