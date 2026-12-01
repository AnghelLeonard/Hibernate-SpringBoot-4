-- Drop schema
DROP SCHEMA IF EXISTS "public" CASCADE;
CREATE SCHEMA "public";

-- Table author
CREATE TABLE "author" (
  "id"      BIGINT        NOT NULL,
  "age"     INTEGER,   
  "version" INTEGER, 
  "genre"   VARCHAR(255),
  "name"    VARCHAR(255),
  CONSTRAINT "author_pk" PRIMARY KEY ("id"));