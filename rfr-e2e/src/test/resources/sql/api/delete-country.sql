DELETE FROM country WHERE code = :code AND id = UUID_TO_BIN(:id, true)
