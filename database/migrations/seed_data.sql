-- 1. System roles
INSERT IGNORE INTO roles (name) VALUES 
('ROLE_CLIENT'),
('ROLE_DISPATCHER'),
('ROLE_TECHNICIAN'),
('ROLE_ADMIN');

-- 2. Test for users (password for all of the account is: password)
INSERT IGNORE INTO users (username, email, password, first_name, last_name, is_enabled) VALUES
('admin', 'admin@cmms.utcn.ro', '$2a$10$dXJ3SW6G7P50lGmMkkmwe.20cQQubK3.HZWzG3YB1tlRy.fqvM/BG', 'System', 'Admin', 1),
('dispatcher', 'dispatcher@cmms.utcn.ro', '$2a$10$dXJ3SW6G7P50lGmMkkmwe.20cQQubK3.HZWzG3YB1tlRy.fqvM/BG', 'Ana', 'Dispatcher', 1),
('tech1', 'tech1@cmms.utcn.ro', '$2a$10$dXJ3SW6G7P50lGmMkkmwe.20cQQubK3.HZWzG3YB1tlRy.fqvM/BG', 'Mihai', 'Tehnician', 1),
('client1', 'client1@cmms.utcn.ro', '$2a$10$dXJ3SW6G7P50lGmMkkmwe.20cQQubK3.HZWzG3YB1tlRy.fqvM/BG', 'Elena', 'Client', 1);

-- 3. Roles association
INSERT IGNORE INTO user_roles (user_id, role_id)
SELECT u.id, r.id FROM users u JOIN roles r ON u.username = 'admin' AND r.name = 'ROLE_ADMIN';

INSERT IGNORE INTO user_roles (user_id, role_id)
SELECT u.id, r.id FROM users u JOIN roles r ON u.username = 'dispatcher' AND r.name = 'ROLE_DISPATCHER';

INSERT IGNORE INTO user_roles (user_id, role_id)
SELECT u.id, r.id FROM users u JOIN roles r ON u.username = 'tech1' AND r.name = 'ROLE_TECHNICIAN';

INSERT IGNORE INTO user_roles (user_id, role_id)
SELECT u.id, r.id FROM users u JOIN roles r ON u.username = 'client1' AND r.name = 'ROLE_CLIENT';