
-- V5__update_tokens_columns.sql
-- увеличиваю поля с VARCHAR(255) на TEXT, чтобы не было проблем с длиной токенов
ALTER TABLE tokens
    ALTER COLUMN token TYPE TEXT,
    ALTER COLUMN refresh_token TYPE TEXT,
    ALTER COLUMN password_reset_token TYPE TEXT;

