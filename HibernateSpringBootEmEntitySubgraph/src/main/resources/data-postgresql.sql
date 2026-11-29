-- Insert authors
INSERT INTO "author" ("id", "age", "name", "genre") VALUES 
  (1, 23, 'Mark Janel', 'Anthology'),
  (2, 43, 'Olivia Goy', 'Horror'),
  (3, 51, 'Quartis Young', 'Anthology'),
  (4, 34, 'Joana Nimar', 'History'),
  (5, 37, 'Larisa Tomay', 'History')
ON CONFLICT ("id") DO NOTHING;

-- Insert books
INSERT INTO "book" ("id", "isbn", "title", "price", "author_id") VALUES 
  (1, '001-JN', 'A History of Ancient Prague', 34, 4),
  (2, '002-JN', 'A People''s History', 44, 4),  
  (3, '001-MJ', 'Cool Anthology', 39, 1),  
  (4, '001-LT', 'Night', 19, 5),
  (5, '002-LT', 'The Histories', 56, 5)
ON CONFLICT ("id") DO NOTHING;

-- Insert reviews
INSERT INTO "review" ("id", "comment", "rating", "book_id") VALUES
  (1, 'Thoroughly researched and engaging.', 5, 1),
  (2, 'A bit dense in the middle chapters.', 4, 1),
  (3, 'Eye-opening historical perspective.', 5, 2),
  (4, 'Great selection of short stories.', 4, 3),
  (5, 'Quick read, slightly predictable ending.', 3, 4),
  (6, 'Masterpiece of ancient historiography.', 5, 5),
  (7, 'Essential reading for history fans.', 5, 5)
ON CONFLICT ("id") DO NOTHING;