-- insert shopping_carts
INSERT INTO "shopping_cart" ("id", "owner") VALUES 
(1, 'Mark Juno'),
(2, 'Elena Vance'),
(3, 'Liam O''Connor');

-- insert shopping_cart_books
INSERT INTO "shopping_cart_books" ("shopping_cart_id", "genre", "isbn", "price", "title") VALUES 
  (1, 'History', '001-JN', 35, 'A History of Ancient Prague'),
  (1, 'Horror', '001-OG', 55, 'Carrie'),
  (1, 'Anthology', '001-MJ', 45, 'The Beatles Anthology'),
  (2, 'Sci-Fi', '002-FH', 40, 'Dune'),
  (2, 'Biography', '002-WI', 50, 'Steve Jobs'),
  (3, 'Fantasy', '003-JR', 60, 'The Hobbit'),
  (3, 'Mystery', '003-AC', 30, 'Murder on the Orient Express'),
  (3, 'Philosophy', '003-MA', 25, 'Meditations');