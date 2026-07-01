-- Flyway migration: initial schema
CREATE TABLE IF NOT EXISTS feedbacks (
    id BINARY(16) PRIMARY KEY,
    comment VARCHAR(4000) NOT NULL,
    submitted_at TIMESTAMP(6) NOT NULL
);

CREATE TABLE IF NOT EXISTS feedbacks_sentiments_scores (
    id BINARY(16) PRIMARY KEY,
    feedback_id BINARY(16) NOT NULL,
    sentiment VARCHAR(64) NOT NULL,
    score DECIMAL(5,2) NOT NULL,
    processed_at TIMESTAMP(6) NOT NULL,
    CONSTRAINT fk_sentiment_feedback FOREIGN KEY (feedback_id) REFERENCES feedbacks(id)
);

ALTER TABLE feedbacks_sentiments_scores ADD CONSTRAINT uc_feedback_sentiment UNIQUE (feedback_id, sentiment);

CREATE TABLE IF NOT EXISTS feedbacks_topics (
    id BINARY(16) PRIMARY KEY,
    feedback_id BINARY(16) NOT NULL,
    topic VARCHAR(64) NOT NULL,
    processed_at TIMESTAMP(6) NOT NULL,
    CONSTRAINT fk_topic_feedback FOREIGN KEY (feedback_id) REFERENCES feedbacks(id)
);

ALTER TABLE feedbacks_topics ADD CONSTRAINT uc_feedback_topic UNIQUE (feedback_id, topic);

