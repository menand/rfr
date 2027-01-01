INSERT INTO country (id, code, name, flag)
SELECT UUID_TO_BIN(:id, true), :code, :name, flag FROM country WHERE code = 'ru' LIMIT 1
