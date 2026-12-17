-- Схема базы данных приложения Погода
-- Выполняется автоматически при старте приложения
CREATE TABLE IF NOT EXISTS favorites (
    id INT AUTO_INCREMENT PRIMARY KEY,
    city_name VARCHAR(100) NOT NULL UNIQUE,
    lat DOUBLE NOT NULL,
    lon DOUBLE NOT NULL
);

CREATE TABLE IF NOT EXISTS last_city (
    id INT PRIMARY KEY,
    city_name VARCHAR(100) NOT NULL,
    lat DOUBLE NOT NULL,
    lon DOUBLE NOT NULL
);

