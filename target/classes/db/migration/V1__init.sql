CREATE EXTENSION IF NOT EXISTS vector;

CREATE TABLE IF NOT EXISTS rag_strategies (
	id  		UUID PRIMARY KEY DEFAULT gen_random_uuid(),
	name		VARCHAR(100)	NOT NULL,
	chunk_size	INTEGER			NOT NULL,
	overlap		INTEGER			NOT NULL,
	k_value		INTEGER			NOT NULL DEFAULT 5,
	is_winner	BOOLEAN			NOT NULL DEFAULT FALSE,
	created_at 	TIMESTAMP 		NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS evaluation_results (
	id 			UUID PRIMARY KEY DEFAULT gen_random_uuid(), 
	strategy_id UUID 			NOT NULL REFERENCES rag_strategies(id),
	trace_id 	VARCHAR(255),
	model_name	VARCHAR(100)	NOT NULL,
	score		NUMERIC(4,3),	
	latency_ms	BIGINT,
	created_at	TIMESTAMP 		NOT NULL DEFAULT NOW()
);

-- two strategies to test with in sprint 1
INSERT INTO rag_strategies (name, chunk_size, overlap, k_value)
VALUES 
	('strategy-a-500-50', 500, 50, 5),
	('strategy-b-300-30', 300, 30, 5);
