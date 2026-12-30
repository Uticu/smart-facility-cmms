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

-- 4. Piese de schimb (inventory_items)
INSERT IGNORE INTO inventory_items (sku, name, description, stock_quantity, min_restock_threshold, unit_price, version) VALUES
('FLT-HVAC-001', 'Air Filter HEPA MERV 13', 'Replacement air filter for VRV/VRF HVAC units', 25, 10, 85.50, 0),
('CNT-ELC-002', '3-Pole Contactor 24V Coil', 'Industrial electrical contactor for control panels', 6, 5, 140.00, 0),
('OIL-HYD-003', 'Hydraulic Oil ISO 46 (5L)', 'Synthetic hydraulic fluid for elevator systems', 3, 5, 220.00, 0);

-- 5. Unelte / resurse alocabile (allocatable_resources)
INSERT IGNORE INTO allocatable_resources (serial_number, name, resource_type) VALUES
('TOOL-THERM-001', 'FLIR E8 Pro Thermal Camera', 'DIAGNOSTIC'),
('TOOL-MULTI-002', 'Fluke 87V Industrial Multimeter', 'ELECTRICAL'),
('TOOL-SCAF-003', 'Heavy-Duty Aluminum Scaffolding 6m', 'ACCESS');

-- test local daca tabela tickets este goala:
INSERT IGNORE INTO assets (serial_number, name, category, location, status)
VALUES ('HVAC-TEST-01', 'Test HVAC Unit', 'HVAC', 'Building A', 'OPERATIONAL');

INSERT INTO tickets (title, description, status, priority, client_id, asset_id)
SELECT 'Test HVAC issue', 'Needed for Phase 4 reservation testing', 'TRIAGED', 'HIGH', u.id, a.id
FROM users u JOIN assets a ON u.username = 'client1' AND a.serial_number = 'HVAC-TEST-01'
LIMIT 1;
