INSERT INTO payment_method (method_code, method_name, icon_url, is_active)
VALUES ('PAYOS', 'PayOS', NULL, TRUE)
ON CONFLICT (method_code) DO UPDATE SET method_name = EXCLUDED.method_name;
