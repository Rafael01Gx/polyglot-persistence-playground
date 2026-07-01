-- Flyway migration: adiciona índices para melhorar consultas por data
-- Tabela feedbacks: índice em submitted_at
-- Tabela feedbacks_sentiments_scores: índice em processed_at
-- Tabela feedbacks_topics: índice em processed_at

CREATE INDEX idx_feedbacks_submitted_at ON feedbacks(submitted_at);

CREATE INDEX idx_feedbacks_sentiments_processed_at ON feedbacks_sentiments_scores(processed_at);

CREATE INDEX idx_feedbacks_topics_processed_at ON feedbacks_topics(processed_at);

