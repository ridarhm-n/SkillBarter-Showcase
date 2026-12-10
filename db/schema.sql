-- Run against a fresh, local MySQL server for a demo. No user data is included.
CREATE DATABASE IF NOT EXISTS skillbarter CHARACTER SET utf8mb4;
USE skillbarter;
CREATE TABLE IF NOT EXISTS students (
  id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  name VARCHAR(100) NOT NULL,
  email VARCHAR(254) NOT NULL UNIQUE,
  department VARCHAR(100) NOT NULL,
  study_year INT NOT NULL,
  password_hash VARCHAR(255) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
