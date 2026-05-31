CREATE USER IF NOT EXISTS 'alkewallet_app'@'localhost' IDENTIFIED BY 'AlkeWallet123!';
CREATE USER IF NOT EXISTS 'alkewallet_app'@'127.0.0.1' IDENTIFIED BY 'AlkeWallet123!';

ALTER USER 'alkewallet_app'@'localhost' IDENTIFIED BY 'AlkeWallet123!';
ALTER USER 'alkewallet_app'@'127.0.0.1' IDENTIFIED BY 'AlkeWallet123!';

GRANT SELECT, INSERT, UPDATE, DELETE, CREATE, DROP, ALTER, INDEX, REFERENCES, EXECUTE, CREATE VIEW, SHOW VIEW
ON `alkewallet_MVVM`.*
TO 'alkewallet_app'@'localhost';

GRANT SELECT, INSERT, UPDATE, DELETE, CREATE, DROP, ALTER, INDEX, REFERENCES, EXECUTE, CREATE VIEW, SHOW VIEW
ON `alkewallet_MVVM`.*
TO 'alkewallet_app'@'127.0.0.1';

FLUSH PRIVILEGES;

SELECT user, host
FROM mysql.user
WHERE user = 'alkewallet_app';

SHOW GRANTS FOR 'alkewallet_app'@'localhost';
