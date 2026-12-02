# Item 22: Why Use Read-Only Entities Whenever You Plan to Propagate Changes in a Future Persistence Context

## Overview
In multi-request workflows (e.g., HTTP long conversations), an entity is fetched in one transaction, modified while detached, and merged in a subsequent transaction. Loading it in **read-only mode** avoids unnecessary memory and CPU overhead during the initial fetch.

## Read-Write vs. Read-Only Mode
| Aspect | Read-Write (`@Transactional`) | Read-Only (`@Transactional(readOnly = true)`) |
| :--- | :--- | :--- |
| **Entity Status** | `MANAGED` | `READ_ONLY` |
| **Hydrated State Snapshot** | Retained in memory (`Object[]`) | Discarded (`null`) |
| **Dirty Checking & Auto-Flush** | Executed at flush time | Disabled (`FlushMode.MANUAL`) |
| **Use Case** | Entity is modified in the *same* transaction | Entity is modified later while detached and merged |

*(Note: If data will **never** be modified, use a DTO/projection instead of a read-only entity.)*

## Workflow Example
```java
// Transaction 1: Fetch in read-only mode (no hydrated snapshot stored)
@Transactional(readOnly = true)
public Author fetchAuthorReadOnlyMode() {
    return authorRepository.findByName("Joana Nimar");
}

// Detached state: Modify entity
Author author = service.fetchAuthorReadOnlyMode();
author.setAge(author.getAge() + 1);

// Transaction 2: Merge changes back into a new Persistence Context
@Transactional
public void updateAuthor(Author author) {
    authorRepository.save(author); // Triggers SELECT + UPDATE via EntityManager.merge()
}
```
