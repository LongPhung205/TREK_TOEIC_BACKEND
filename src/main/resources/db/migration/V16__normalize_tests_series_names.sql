-- Normalize series column in tests table to match test_series.series_name
UPDATE tests t
SET series = s.series_name
FROM test_series s
WHERE t.series_id = s.id;
