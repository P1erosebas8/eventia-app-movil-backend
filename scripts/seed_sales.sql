-- ============================================================
-- Eventia - Seed de ventas de prueba
-- ============================================================
-- Inserta 6 ordenes PAID (14 tickets, S/ 2,120.00) repartidas
-- entre los 6 eventos iniciales, y 1 orden PENDING de control
-- que el dashboard NO debe contabilizar.
--
-- Tambien descuenta el stock de cada tipo de entrada, de modo
-- que se mantiene: stock inicial = disponible + vendidos.
--
-- Es idempotente: si ya existen ordenes con transaction_id
-- 'SEED-TXN-*', no vuelve a insertar nada.
--
-- Uso local (MySQL):
--   mysql -u root -p eventia_db < scripts/seed_sales.sql
--
-- Uso en la nube:
--   mysql -h HOST -P PORT -u USUARIO -p NOMBRE_BD < scripts/seed_sales.sql
--
-- Requisito: el backend debe haberse iniciado al menos una vez
-- para que existan las tablas, los 6 eventos y los usuarios.
-- ============================================================

DROP PROCEDURE IF EXISTS seed_eventia_sales;

DELIMITER $$

CREATE PROCEDURE seed_eventia_sales()
BEGIN
    IF EXISTS (SELECT 1 FROM orders WHERE transaction_id LIKE 'SEED-TXN-%') THEN
        SELECT 'Seed ya aplicado: no se insertaron datos duplicados.' AS resultado;
    ELSE
        START TRANSACTION;

        -- ====================================================
        -- Orden 1: cliente 3 - Festival Neon Wave (evento 1)
        -- 2 General + 1 VIP = 345.00
        -- ====================================================
        INSERT INTO orders (authorization_code, created_at, discount_amount, payment_method, payment_status, total_amount, transaction_id, updated_at, id_user)
        VALUES ('SEED-AUTH-001', NOW(6), 0, 'CARD', 'PAID', 345.00, 'SEED-TXN-001', NOW(6), 3);
        SET @o1 = LAST_INSERT_ID();

        INSERT INTO order_details (discount_applied, quantity, subtotal, unit_price, id_order, id_ticket_type)
        VALUES (0, 2, 170.00, 85.00, @o1, 1);
        SET @d1 = LAST_INSERT_ID();

        INSERT INTO order_details (discount_applied, quantity, subtotal, unit_price, id_order, id_ticket_type)
        VALUES (0, 1, 175.00, 175.00, @o1, 2);
        SET @d2 = LAST_INSERT_ID();

        INSERT INTO tickets (created_at, redeemed_at, status, updated_at, id_order_detail) VALUES
         (NOW(6), NULL, 'VALID', NOW(6), @d1),
         (NOW(6), NULL, 'VALID', NOW(6), @d1),
         (NOW(6), NULL, 'VALID', NOW(6), @d2);

        UPDATE ticket_types SET available_capacity = available_capacity - 2, updated_at = NOW(6) WHERE id = 1;
        UPDATE ticket_types SET available_capacity = available_capacity - 1, updated_at = NOW(6) WHERE id = 2;

        -- ====================================================
        -- Orden 2: cliente 4 - Peru Tech & AI Summit (evento 2)
        -- 1 VIP + 1 VIP+ = 700.00
        -- ====================================================
        INSERT INTO orders (authorization_code, created_at, discount_amount, payment_method, payment_status, total_amount, transaction_id, updated_at, id_user)
        VALUES ('SEED-AUTH-002', NOW(6), 0, 'CARD', 'PAID', 700.00, 'SEED-TXN-002', NOW(6), 4);
        SET @o2 = LAST_INSERT_ID();

        INSERT INTO order_details (discount_applied, quantity, subtotal, unit_price, id_order, id_ticket_type)
        VALUES (0, 1, 250.00, 250.00, @o2, 5);
        SET @d3 = LAST_INSERT_ID();

        INSERT INTO order_details (discount_applied, quantity, subtotal, unit_price, id_order, id_ticket_type)
        VALUES (0, 1, 450.00, 450.00, @o2, 6);
        SET @d4 = LAST_INSERT_ID();

        INSERT INTO tickets (created_at, redeemed_at, status, updated_at, id_order_detail) VALUES
         (NOW(6), NULL, 'VALID', NOW(6), @d3),
         (NOW(6), NULL, 'VALID', NOW(6), @d4);

        UPDATE ticket_types SET available_capacity = available_capacity - 1, updated_at = NOW(6) WHERE id = 5;
        UPDATE ticket_types SET available_capacity = available_capacity - 1, updated_at = NOW(6) WHERE id = 6;

        -- ====================================================
        -- Orden 3: cliente 3 - Indie Rock & Pop Sessions (evento 5)
        -- 3 General = 210.00
        -- ====================================================
        INSERT INTO orders (authorization_code, created_at, discount_amount, payment_method, payment_status, total_amount, transaction_id, updated_at, id_user)
        VALUES ('SEED-AUTH-003', NOW(6), 0, 'CARD', 'PAID', 210.00, 'SEED-TXN-003', NOW(6), 3);
        SET @o3 = LAST_INSERT_ID();

        INSERT INTO order_details (discount_applied, quantity, subtotal, unit_price, id_order, id_ticket_type)
        VALUES (0, 3, 210.00, 70.00, @o3, 13);
        SET @d5 = LAST_INSERT_ID();

        INSERT INTO tickets (created_at, redeemed_at, status, updated_at, id_order_detail) VALUES
         (NOW(6), NULL, 'VALID', NOW(6), @d5),
         (NOW(6), NULL, 'VALID', NOW(6), @d5),
         (NOW(6), NULL, 'VALID', NOW(6), @d5);

        UPDATE ticket_types SET available_capacity = available_capacity - 3, updated_at = NOW(6) WHERE id = 13;

        -- ====================================================
        -- Orden 4: cliente 4 - Noche de Jazz & Maridaje (evento 3)
        -- 2 VIP + 1 General = 415.00
        -- ====================================================
        INSERT INTO orders (authorization_code, created_at, discount_amount, payment_method, payment_status, total_amount, transaction_id, updated_at, id_user)
        VALUES ('SEED-AUTH-004', NOW(6), 0, 'CARD', 'PAID', 415.00, 'SEED-TXN-004', NOW(6), 4);
        SET @o4 = LAST_INSERT_ID();

        INSERT INTO order_details (discount_applied, quantity, subtotal, unit_price, id_order, id_ticket_type)
        VALUES (0, 2, 320.00, 160.00, @o4, 8);
        SET @d6 = LAST_INSERT_ID();

        INSERT INTO order_details (discount_applied, quantity, subtotal, unit_price, id_order, id_ticket_type)
        VALUES (0, 1, 95.00, 95.00, @o4, 7);
        SET @d7 = LAST_INSERT_ID();

        INSERT INTO tickets (created_at, redeemed_at, status, updated_at, id_order_detail) VALUES
         (NOW(6), NULL, 'VALID', NOW(6), @d6),
         (NOW(6), NULL, 'VALID', NOW(6), @d6),
         (NOW(6), NULL, 'VALID', NOW(6), @d7);

        UPDATE ticket_types SET available_capacity = available_capacity - 2, updated_at = NOW(6) WHERE id = 8;
        UPDATE ticket_types SET available_capacity = available_capacity - 1, updated_at = NOW(6) WHERE id = 7;

        -- ====================================================
        -- Orden 5: cliente 3 - Hamlet (evento 4)
        -- 2 VIP+ = 400.00
        -- ====================================================
        INSERT INTO orders (authorization_code, created_at, discount_amount, payment_method, payment_status, total_amount, transaction_id, updated_at, id_user)
        VALUES ('SEED-AUTH-005', NOW(6), 0, 'CARD', 'PAID', 400.00, 'SEED-TXN-005', NOW(6), 3);
        SET @o5 = LAST_INSERT_ID();

        INSERT INTO order_details (discount_applied, quantity, subtotal, unit_price, id_order, id_ticket_type)
        VALUES (0, 2, 400.00, 200.00, @o5, 12);
        SET @d8 = LAST_INSERT_ID();

        INSERT INTO tickets (created_at, redeemed_at, status, updated_at, id_order_detail) VALUES
         (NOW(6), NULL, 'VALID', NOW(6), @d8),
         (NOW(6), NULL, 'VALID', NOW(6), @d8);

        UPDATE ticket_types SET available_capacity = available_capacity - 2, updated_at = NOW(6) WHERE id = 12;

        -- ====================================================
        -- Orden 6: cliente 4 - Lima Startup Weekend (evento 6)
        -- 1 General = 50.00
        -- ====================================================
        INSERT INTO orders (authorization_code, created_at, discount_amount, payment_method, payment_status, total_amount, transaction_id, updated_at, id_user)
        VALUES ('SEED-AUTH-006', NOW(6), 0, 'CARD', 'PAID', 50.00, 'SEED-TXN-006', NOW(6), 4);
        SET @o6 = LAST_INSERT_ID();

        INSERT INTO order_details (discount_applied, quantity, subtotal, unit_price, id_order, id_ticket_type)
        VALUES (0, 1, 50.00, 50.00, @o6, 16);
        SET @d9 = LAST_INSERT_ID();

        INSERT INTO tickets (created_at, redeemed_at, status, updated_at, id_order_detail) VALUES
         (NOW(6), NULL, 'VALID', NOW(6), @d9);

        UPDATE ticket_types SET available_capacity = available_capacity - 1, updated_at = NOW(6) WHERE id = 16;

        -- ====================================================
        -- Orden 7 (control): PENDING - NO debe sumar en el dashboard
        -- 1 VIP+ = 280.00
        -- ====================================================
        INSERT INTO orders (authorization_code, created_at, discount_amount, payment_method, payment_status, total_amount, transaction_id, updated_at, id_user)
        VALUES ('SEED-AUTH-007', NOW(6), 0, 'CARD', 'PENDING', 280.00, 'SEED-TXN-007', NOW(6), 3);
        SET @o7 = LAST_INSERT_ID();

        INSERT INTO order_details (discount_applied, quantity, subtotal, unit_price, id_order, id_ticket_type)
        VALUES (0, 1, 280.00, 280.00, @o7, 3);

        COMMIT;

        SELECT 'Seed aplicado: 6 ordenes PAID (S/ 2,120.00), 14 tickets y 1 orden PENDING de control.' AS resultado;
    END IF;
END$$

DELIMITER ;

CALL seed_eventia_sales();
DROP PROCEDURE seed_eventia_sales;

-- Para volver a probar desde cero, lo mas simple es eliminar la base
-- y dejar que el backend la recree al iniciar:
--   DROP DATABASE eventia_db;
