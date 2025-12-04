-- Ensure quiz_questions table contains metadata columns used by QuizService

-- Add score column if missing
SET @score_exists := (
    SELECT COUNT(*)
    FROM INFORMATION_SCHEMA.COLUMNS
    WHERE TABLE_NAME = 'quiz_questions'
      AND TABLE_SCHEMA = DATABASE()
      AND COLUMN_NAME = 'score'
);
SET @sql_score := IF(@score_exists = 0,
    'ALTER TABLE quiz_questions ADD COLUMN score INT DEFAULT 0',
    'SELECT 1');
PREPARE stmt_score FROM @sql_score;
EXECUTE stmt_score;
DEALLOCATE PREPARE stmt_score;

-- Add order_index column if missing
SET @order_exists := (
    SELECT COUNT(*)
    FROM INFORMATION_SCHEMA.COLUMNS
    WHERE TABLE_NAME = 'quiz_questions'
      AND TABLE_SCHEMA = DATABASE()
      AND COLUMN_NAME = 'order_index'
);
SET @sql_order := IF(@order_exists = 0,
    'ALTER TABLE quiz_questions ADD COLUMN order_index INT DEFAULT 0',
    'SELECT 1');
PREPARE stmt_order FROM @sql_order;
EXECUTE stmt_order;
DEALLOCATE PREPARE stmt_order;

