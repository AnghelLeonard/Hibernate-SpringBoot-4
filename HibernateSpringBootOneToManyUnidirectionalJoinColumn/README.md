# Item 2: Why You Should Avoid the Unidirectional `@OneToMany` Association

Omitting `@ManyToOne` on the child entity causes significant schema and SQL performance penalties.

## Comparison of Unidirectional `@OneToMany` Variants

| Variant | Database Impact | DML / Performance Penalty |
| :--- | :--- | :--- |
| **Regular Unidirectional `@OneToMany`** | Creates a third junction table (`author_books`) with two foreign keys. | Adding or removing a child triggers `DELETE` of all parent links in the junction table followed by re-inserting remaining links, causing index fragmentation and WAL bloat. |
| **With `@OrderColumn`** | Adds an ordering column (`books_order`) to the junction table. | Avoids full delete-and-reinsert on tail operations, but removing elements near the start of the list triggers multiple `UPDATE` statements to shift indexes. |
| **With `@JoinColumn`** | Eliminates the junction table by placing the foreign key in the child table. | Still triggers extra `UPDATE` statements when inserting children or setting the foreign key to `NULL` before deletion. |

## Key Takeaway

Always favor a **bidirectional `@OneToMany`** or a **unidirectional `@ManyToOne`** over a unidirectional `@OneToMany`.
