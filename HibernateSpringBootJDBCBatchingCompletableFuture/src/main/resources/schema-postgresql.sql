-- Drop schema
DROP SCHEMA IF EXISTS "public" CASCADE;
CREATE SCHEMA "public";

-- Create the "lots" table 
CREATE TABLE "lots" (
  "lot" jsonb DEFAULT NULL
);