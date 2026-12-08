-- Keep the Sandbox method for existing transactions and environments.
-- Production transactions use a separate method code so reports retain the environment.
INSERT INTO payment_method (method_code, method_name, icon_url, is_active)
VALUES ('SEPAY', 'SePay Payment Gateway', '/assets/icons/sepay.svg', TRUE)
ON CONFLICT (method_code) DO NOTHING;
