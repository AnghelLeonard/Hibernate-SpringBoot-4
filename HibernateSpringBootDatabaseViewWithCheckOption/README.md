# Item 121: Why and How to Use `WITH CHECK OPTION`

* **Core Idea:** Without `WITH CHECK OPTION`, an updatable view lets you insert or update rows that disappear from the view because they violate its `WHERE` filter. Adding `WITH CHECK OPTION` forces the database to reject changes that fall outside the view's condition.

```sql
CREATE OR REPLACE VIEW "author_anthology_view"
AS
SELECT a."id", a."name", a."age", a."genre" FROM "author" a 
WHERE a."genre" = 'Anthology' WITH CHECK OPTION;
```
