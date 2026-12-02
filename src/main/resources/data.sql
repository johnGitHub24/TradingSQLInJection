-- 虛構種子資料（禁止部署公開網路）
-- LAB-FIXTURE（EOS security.md §機密與 .env SOP · C 級）：下列帳密為刻意弱點的教學靶場固定值，
-- 供 Vulnerable／Secure 對照（password_plain 外洩情境）；非真實機密，不得沿用到任何真實系統。
DELETE FROM scoped_account_roles;
DELETE FROM scoped_accounts;
DELETE FROM demo_roles;
DELETE FROM demo_orgs;
DELETE FROM demo_orders;
DELETE FROM demo_balances;
DELETE FROM users;

INSERT INTO users (id, username, email, role, password_plain, password_hash) VALUES
    (1, 'admin', 'admin@example.local', 'ADMIN', 'admin123', '{noop-demo}admin123'),
    (2, 'alice', 'alice@example.local', 'USER',  'alice-pass', '{noop-demo}alice-pass'),
    (3, 'bob',   'bob@example.local',   'USER',  'bob-pass',   '{noop-demo}bob-pass');

INSERT INTO demo_orders (id, owner_username, symbol, amount) VALUES
    (101, 'alice', 'AAPL', 1000.00),
    (102, 'bob',   'TSLA',  500.00),
    (103, 'admin', 'MSFT', 2500.00);

INSERT INTO demo_balances (username, balance) VALUES
    ('alice', 10000.00),
    ('bob',    8000.00),
    ('admin', 50000.00);

-- 組織階層：總部(10) -> 北區交易組(20)、南區交易組(30)；外部合作組(40) 用於測「原組織不在清單但未變動應放行」
INSERT INTO demo_orgs (id, code, name, parent_id, is_del) VALUES
    (10, 'HQ',      '總部管理處', NULL, FALSE),
    (20, 'NORTH',   '北區交易組', 10,   FALSE),
    (30, 'SOUTH',   '南區交易組', 10,   FALSE),
    (40, 'PARTNER', '外部合作組', NULL, FALSE);

-- 角色階層（由高到低）：ROLE_ADMIN > ROLE_HQ_MANAGER > ROLE_TEAM_LEAD > ROLE_MEMBER
INSERT INTO demo_roles (id, authority, label) VALUES
    (1, 'ROLE_ADMIN',      '系統管理員'),
    (2, 'ROLE_HQ_MANAGER', '總部管理員'),
    (3, 'ROLE_TEAM_LEAD',  '組別管理員'),
    (4, 'ROLE_MEMBER',     '一般組員');

-- 帳號：207 雖在北區(20)，但具 ROLE_ADMIN，北區組長必須被 notHigherSql 排除
INSERT INTO scoped_accounts (id, username, display_name, org_id, status) VALUES
    (201, 'sys_admin',     '系統維護者',   10, 'ACTIVE'),
    (202, 'hq_mgr',        '總部主管',     10, 'ACTIVE'),
    (203, 'north_lead',    '北區組長',     20, 'ACTIVE'),
    (204, 'north_trader',  '北區交易員',   20, 'ACTIVE'),
    (205, 'south_lead',    '南區組長',     30, 'ACTIVE'),
    (206, 'south_trader',  '南區交易員',   30, 'ACTIVE'),
    (207, 'north_admin',   '北區系統維運', 20, 'ACTIVE'),
    (208, 'partner_staff', '北區委外支援', 40, 'ACTIVE');

-- 309 為刻意無所屬帳號的孤兒紀錄（account_id = NULL），測 NO_ROOT
INSERT INTO scoped_account_roles (id, account_id, role_id) VALUES
    (301, 201, 1),
    (302, 202, 2),
    (303, 203, 3),
    (304, 204, 4),
    (305, 205, 3),
    (306, 206, 4),
    (307, 207, 1),
    (308, 208, 4),
    (309, NULL, 4);
