-- ===================================================================
-- Migration: V22__fix_test_series_encoding.sql
-- Description: Corrects character encoding in test_series description column
-- ===================================================================

UPDATE test_series SET description = 'Bộ đề thi TOEIC chuẩn ETS cập nhật mới nhất năm 2026' WHERE series_code = 'ETS_2026';
UPDATE test_series SET description = 'Bộ đề thi TOEIC chuẩn ETS phát hành năm 2024' WHERE series_code = 'ETS_2024';
UPDATE test_series SET description = 'Bộ đề thi TOEIC chuẩn ETS phát hành năm 2023' WHERE series_code = 'ETS_2023';
UPDATE test_series SET description = 'Bộ đề thi TOEIC chuẩn ETS phát hành năm 2022' WHERE series_code = 'ETS_2022';
UPDATE test_series SET description = 'Bộ đề thi TOEIC chuẩn ETS phát hành năm 2020' WHERE series_code = 'ETS_2020';
UPDATE test_series SET description = 'Bộ đề thi TOEIC chuẩn ETS phát hành năm 2019' WHERE series_code = 'ETS_2019';
UPDATE test_series SET description = 'Bộ đề thi TOEIC chuẩn ETS phát hành năm 2018' WHERE series_code = 'ETS_2018';
UPDATE test_series SET description = 'Bộ đề thi Hackers TOEIC nâng cao tập 3' WHERE series_code = 'HACKER_3';
UPDATE test_series SET description = 'Bộ đề thi Hackers TOEIC nâng cao tập 2' WHERE series_code = 'HACKER_2';
