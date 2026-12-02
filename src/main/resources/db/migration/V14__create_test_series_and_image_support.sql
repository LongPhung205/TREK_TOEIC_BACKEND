-- ===================================================================
-- Migration: V14__create_test_series_and_image_support.sql
-- Description: Creates test_series table (bộ đề) and adds image_url
--              and series_id to tests table. All tests inherit series cover image.
-- ===================================================================

-- 1. Create table test_series
CREATE TABLE IF NOT EXISTS test_series (
    id BIGSERIAL PRIMARY KEY,
    series_code VARCHAR(100) UNIQUE NOT NULL,
    series_name VARCHAR(255) UNIQUE NOT NULL,
    category VARCHAR(50) NOT NULL DEFAULT 'ETS',
    image_url VARCHAR(500),
    description TEXT,
    target_year INT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    is_deleted BOOLEAN NOT NULL DEFAULT FALSE
);

-- 2. Add series_id and image_url to tests table
ALTER TABLE tests ADD COLUMN IF NOT EXISTS series_id BIGINT REFERENCES test_series(id) ON DELETE SET NULL;
ALTER TABLE tests ADD COLUMN IF NOT EXISTS image_url VARCHAR(500);

-- 3. Seed initial 9 test series
INSERT INTO test_series (series_code, series_name, category, image_url, description, target_year)
VALUES
    ('ETS_2026', 'ETS 2026', 'ETS', '/images/series/ets-2026.png', 'Bộ đề thi TOEIC chuẩn ETS cập nhật mới nhất năm 2026', 2026),
    ('ETS_2024', 'ETS 2024', 'ETS', '/images/series/ets-2024.png', 'Bộ đề thi TOEIC chuẩn ETS phát hành năm 2024', 2024),
    ('ETS_2023', 'ETS 2023', 'ETS', '/images/series/ets-2023.png', 'Bộ đề thi TOEIC chuẩn ETS phát hành năm 2023', 2023),
    ('ETS_2022', 'ETS 2022', 'ETS', '/images/series/ets-2022.png', 'Bộ đề thi TOEIC chuẩn ETS phát hành năm 2022', 2022),
    ('ETS_2020', 'ETS 2020', 'ETS', '/images/series/ets-2020.png', 'Bộ đề thi TOEIC chuẩn ETS phát hành năm 2020', 2020),
    ('ETS_2019', 'ETS 2019', 'ETS', '/images/series/ets-2019.png', 'Bộ đề thi TOEIC chuẩn ETS phát hành năm 2019', 2019),
    ('ETS_2018', 'ETS 2018', 'ETS', '/images/series/ets-2018.png', 'Bộ đề thi TOEIC chuẩn ETS phát hành năm 2018', 2018),
    ('HACKER_3', 'Hacker 3', 'HACKER', '/images/series/hacker-3.png', 'Bộ đề thi Hackers TOEIC nâng cao tập 3', 2023),
    ('HACKER_2', 'Hacker 2', 'HACKER', '/images/series/hacker-2.png', 'Bộ đề thi Hackers TOEIC nâng cao tập 2', 2022)
ON CONFLICT (series_code) DO NOTHING;

-- 4. Link existing tests to test_series and inherit cover image
UPDATE tests t
SET series_id = s.id,
    image_url = COALESCE(t.image_url, s.image_url)
FROM test_series s
WHERE LOWER(TRIM(t.series)) = LOWER(TRIM(s.series_name))
   OR LOWER(TRIM(t.series)) = LOWER(TRIM(s.series_code));

-- 5. Add index on tests.series_id
CREATE INDEX IF NOT EXISTS idx_tests_series_id ON tests(series_id);
