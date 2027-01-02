SELECT COUNT(*) FROM authority WHERE authority = :authority
AND user_id = (SELECT id FROM `user` WHERE username = :username)
