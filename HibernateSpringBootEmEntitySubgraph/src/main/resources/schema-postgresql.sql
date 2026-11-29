-- Drop schema
DROP SCHEMA IF EXISTS "public" CASCADE;
CREATE SCHEMA "public";

-- Table author
CREATE TABLE IF NOT EXISTS "author" (
    "id"    BIGINT  PRIMARY KEY,
    "age"   INTEGER NOT NULL,
    "name"  VARCHAR(255),
    "genre" VARCHAR(255)
);

-- Table book
CREATE TABLE IF NOT EXISTS "book" (
    "id"        BIGINT PRIMARY KEY,
    "isbn"      VARCHAR(255),
    "title"     VARCHAR(255),
    "price"     INTEGER NOT NULL,
    "author_id" BIGINT,
    CONSTRAINT "fk_book_author"
        FOREIGN KEY ("author_id") REFERENCES "author" ("id")
);

-- Table review
CREATE TABLE IF NOT EXISTS "review" (
    "id"      BIGINT  PRIMARY KEY,
    "comment" VARCHAR(255),
    "rating"  INTEGER NOT NULL,
    "book_id" BIGINT,
    CONSTRAINT "fk_review_book"
        FOREIGN KEY ("book_id") REFERENCES "book" ("id")
);