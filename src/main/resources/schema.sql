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

-- IDOR／BOLA 進階（角色 × 跨組別範圍控制，對照 lcfc／swip Policy + Interceptor）
CREATE TABLE IF NOT EXISTS demo_orgs (
    id        BIGINT PRIMARY KEY,
    code      VARCHAR(32)  NOT NULL UNIQUE,
    name      VARCHAR(64)  NOT NULL,
    parent_id BIGINT,
    is_del    BOOLEAN      NOT NULL DEFAULT FALSE
);

CREATE TABLE IF NOT EXISTS demo_roles (
    id        BIGINT PRIMARY KEY,
    authority VARCHAR(64)  NOT NULL UNIQUE,
    label     VARCHAR(64)  NOT NULL
);

CREATE TABLE IF NOT EXISTS scoped_accounts (
    id           BIGINT PRIMARY KEY,
    username     VARCHAR(64) NOT NULL UNIQUE,
    display_name VARCHAR(64) NOT NULL,
    org_id       BIGINT      NOT NULL,
    status       VARCHAR(16) NOT NULL
);

CREATE TABLE IF NOT EXISTS scoped_account_roles (
    id         BIGINT PRIMARY KEY,
    account_id BIGINT,
    role_id    BIGINT NOT NULL
);
