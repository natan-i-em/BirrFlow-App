CREATE TABLE IF NOT EXISTS api_usage (
  user_hash TEXT NOT NULL,
  operation TEXT NOT NULL,
  usage_date TEXT NOT NULL,
  count INTEGER NOT NULL,
  PRIMARY KEY (user_hash, operation, usage_date)
);
