-- ============================================================================
-- ILOVETOKENS ADVANCED ANALYTICAL SQL QUERIES
-- High-signal SQL queries demonstrating window functions, CTEs & ROI metrics
-- ============================================================================

-- 1. Cumulative Token & Dollar Savings Over Time (Window Function Running Total)
-- Computes the running total of tokens saved and total API cost saved in USD
SELECT 
    job_id,
    title,
    mode,
    tokens_saved,
    cost_saved_usd,
    created_at,
    SUM(tokens_saved) OVER (
        ORDER BY created_at 
        ROWS BETWEEN UNBOUNDED PRECEDING AND CURRENT ROW
    ) AS cumulative_tokens_saved,
    SUM(cost_saved_usd) OVER (
        ORDER BY created_at 
        ROWS BETWEEN UNBOUNDED PRECEDING AND CURRENT ROW
    ) AS cumulative_usd_saved
FROM prompt_jobs
ORDER BY created_at DESC;

-- 2. Compression Mode Efficiency & Semantic Retention Breakdown (Aggregate CTE)
WITH ModeStats AS (
    SELECT 
        mode,
        COUNT(*) AS total_optimizations,
        AVG(original_tokens) AS avg_original_tokens,
        AVG(compressed_tokens) AS avg_compressed_tokens,
        AVG(compression_ratio) * 100.0 AS avg_reduction_percent,
        AVG(semantic_score) * 100.0 AS avg_semantic_retention_percent,
        SUM(tokens_saved) AS total_tokens_saved,
        SUM(cost_saved_usd) AS total_dollars_saved
    FROM prompt_jobs
    GROUP BY mode
)
SELECT 
    mode,
    total_optimizations,
    ROUND(avg_reduction_percent, 1) AS avg_reduction_pct,
    ROUND(avg_semantic_retention_percent, 1) AS avg_semantic_retention_pct,
    total_tokens_saved,
    ROUND(total_dollars_saved, 4) AS total_dollars_saved
FROM ModeStats
ORDER BY avg_reduction_pct DESC;

-- 3. Top High-ROI Prompt Optimizations (Ranked by Token Reduction)
SELECT 
    job_id,
    title,
    original_tokens,
    compressed_tokens,
    tokens_saved,
    ROUND(compression_ratio * 100.0, 1) AS pct_saved,
    latency_saved_ms,
    ROUND(cost_saved_usd, 5) AS usd_saved
FROM prompt_jobs
ORDER BY tokens_saved DESC
LIMIT 10;
