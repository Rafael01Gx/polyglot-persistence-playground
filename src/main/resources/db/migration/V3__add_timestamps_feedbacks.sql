ALTER TABLE feedbacks ADD COLUMN sentiments_analyzed_at TIMESTAMP(6) NULL;
ALTER TABLE feedbacks ADD COLUMN topics_classified_at TIMESTAMP(6) NULL;
ALTER TABLE feedbacks ADD COLUMN processed_at TIMESTAMP(6) NULL;

update feedbacks f
set f.topics_classified_at = (select max(t.processed_at) from feedbacks_topics t where t.feedback_id = f.id)
  , f.sentiments_analyzed_at = (select max(t.processed_at) from feedbacks_sentiments_scores t where t.feedback_id = f.id)
  , f.processed_at = CASE
                         WHEN f.topics_classified_at IS NULL THEN NULL
                         WHEN f.sentiments_analyzed_at IS NULL THEN NULL
                         ELSE GREATEST(f.topics_classified_at, f.sentiments_analyzed_at)
    END
where f.processed_at IS NULL;
