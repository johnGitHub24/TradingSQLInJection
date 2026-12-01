-- 虛構種子資料（禁止部署公開網路）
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
