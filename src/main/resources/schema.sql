-- Demo schema：虛構資料（本機練習用）
CREATE TABLE IF NOT EXISTS users (
    id          BIGINT PRIMARY KEY,
    username    VARCHAR(64)  NOT NULL UNIQUE,
    email       VARCHAR(128) NOT NULL,
    role        VARCHAR(32)  NOT NULL,
    password_plain VARCHAR(64) NOT NULL,
    password_hash  VARCHAR(128) NOT NULL
);

CREATE TABLE IF NOT EXISTS demo_orders (
    id             BIGINT PRIMARY KEY,
    owner_username VARCHAR(64) NOT NULL,
    symbol         VARCHAR(32) NOT NULL,
    amount         DECIMAL(18, 2) NOT NULL
);

CREATE TABLE IF NOT EXISTS demo_balances (
    username VARCHAR(64) PRIMARY KEY,
    balance  DECIMAL(18, 2) NOT NULL
);
