-- Drop schema
DROP SCHEMA IF EXISTS "public" CASCADE;
CREATE SCHEMA "public";

-- Create the "ints" table 
CREATE TABLE "ints" (
  "nr" INTEGER DEFAULT NULL
);
