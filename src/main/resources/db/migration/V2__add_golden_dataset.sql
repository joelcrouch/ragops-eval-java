CREATE TABLE IF NOT EXISTS golden_dataset (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    prompt TEXT NOT NULL,
    expected_source VARCHAR(255),
    expected_answer TEXT
);
