-- =====================================================================
--  SCORPION GYM - Control de gimnasio y membresías
--  Base de datos para MySQL 8.0 o superior
--
--  Importar desde la terminal (en la carpeta database):
--      mysql -u root -p < scorpion_gym.sql
--  (si su usuario root no tiene contraseña:  mysql -u root < scorpion_gym.sql)
--  o en MySQL Workbench: File > Open SQL Script, y ejecutar todo (rayo).
--
--  ATENCION: crea (o reemplaza) la base de datos scorpion_gym.
--
--  Usuarios iniciales (cambie las contraseñas al entrar, en Mi perfil):
--      admin      / admin123      (Administrador)
--      recepcion  / recepcion123  (Recepcionista)
--  Desarrollado por Scorpion Security - San Juan del Rio, Qro.
-- =====================================================================

SET NAMES utf8mb4;

DROP DATABASE IF EXISTS `scorpion_gym`;
CREATE DATABASE `scorpion_gym` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE `scorpion_gym`;

CREATE TABLE `settings` (
  `skey`   VARCHAR(60)  NOT NULL,
  `svalue` VARCHAR(255) NOT NULL DEFAULT '',
  PRIMARY KEY (`skey`)
) ENGINE=InnoDB;

CREATE TABLE `users` (
  `id`        INT          NOT NULL AUTO_INCREMENT,
  `full_name` VARCHAR(100) NOT NULL,
  `username`  VARCHAR(40)  NOT NULL,
  `password`  VARCHAR(255) NOT NULL COMMENT 'Hash PBKDF2',
  `role`      VARCHAR(20)  NOT NULL DEFAULT 'Recepcionista',
  `phone`     VARCHAR(20)  DEFAULT NULL,
  `email`     VARCHAR(120) DEFAULT NULL,
  `active`    TINYINT(1)   NOT NULL DEFAULT 1,
  `created`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_users_username` (`username`),
  CONSTRAINT `chk_users_role` CHECK (`role` IN ('Administrador', 'Recepcionista'))
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- Socios
-- ---------------------------------------------------------------------
CREATE TABLE `members` (
  `id`                INT          NOT NULL AUTO_INCREMENT,
  `full_name`         VARCHAR(120) NOT NULL,
  `phone`             VARCHAR(20)  DEFAULT NULL,
  `email`             VARCHAR(120) DEFAULT NULL,
  `birth_date`        DATE         DEFAULT NULL,
  `emergency_contact` VARCHAR(150) DEFAULT NULL,
  `notes`             VARCHAR(255) DEFAULT NULL,
  `active`            TINYINT(1)   NOT NULL DEFAULT 1,
  `created`           DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_members_name` (`full_name`),
  KEY `idx_members_phone` (`phone`)
) ENGINE=InnoDB AUTO_INCREMENT=1001;

-- ---------------------------------------------------------------------
-- Planes y membresias (pagos)
-- ---------------------------------------------------------------------
CREATE TABLE `plans` (
  `id`            INT           NOT NULL AUTO_INCREMENT,
  `name`          VARCHAR(60)   NOT NULL,
  `duration_days` INT           NOT NULL,
  `price`         DECIMAL(10,2) NOT NULL,
  `description`   VARCHAR(255)  DEFAULT NULL,
  `active`        TINYINT(1)    NOT NULL DEFAULT 1,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_plans_name` (`name`),
  CONSTRAINT `chk_plans` CHECK (`duration_days` > 0 AND `price` >= 0)
) ENGINE=InnoDB;

CREATE TABLE `memberships` (
  `id`             INT           NOT NULL AUTO_INCREMENT,
  `member_id`      INT           NOT NULL,
  `plan_id`        INT           NOT NULL,
  `start_date`     DATE          NOT NULL,
  `end_date`       DATE          NOT NULL,
  `price`          DECIMAL(10,2) NOT NULL,
  `payment_method` VARCHAR(20)   NOT NULL DEFAULT 'Efectivo',
  `amount_paid`    DECIMAL(12,2) DEFAULT NULL,
  `change_given`   DECIMAL(12,2) DEFAULT NULL,
  `status`         VARCHAR(12)   NOT NULL DEFAULT 'Pagada',
  `user_id`        INT           NOT NULL,
  `created`        DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_ms_member_end` (`member_id`, `end_date`),
  KEY `idx_ms_created` (`created`),
  CONSTRAINT `fk_ms_member` FOREIGN KEY (`member_id`) REFERENCES `members` (`id`) ON UPDATE CASCADE,
  CONSTRAINT `fk_ms_plan` FOREIGN KEY (`plan_id`) REFERENCES `plans` (`id`) ON UPDATE CASCADE,
  CONSTRAINT `fk_ms_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON UPDATE CASCADE,
  CONSTRAINT `chk_ms_dates` CHECK (`end_date` >= `start_date`),
  CONSTRAINT `chk_ms_status` CHECK (`status` IN ('Pagada', 'Cancelada'))
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- Asistencias (entradas al gimnasio)
-- ---------------------------------------------------------------------
CREATE TABLE `attendance` (
  `id`        INT      NOT NULL AUTO_INCREMENT,
  `member_id` INT      NOT NULL,
  `check_in`  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `user_id`   INT      NOT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_att_date` (`check_in`),
  CONSTRAINT `fk_att_member` FOREIGN KEY (`member_id`) REFERENCES `members` (`id`) ON UPDATE CASCADE ON DELETE CASCADE,
  CONSTRAINT `fk_att_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON UPDATE CASCADE
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- Productos y ventas de mostrador
-- ---------------------------------------------------------------------
CREATE TABLE `products` (
  `id`         INT           NOT NULL AUTO_INCREMENT,
  `barcode`    VARCHAR(40)   NOT NULL,
  `name`       VARCHAR(120)  NOT NULL,
  `cost_price` DECIMAL(10,2) NOT NULL DEFAULT 0.00,
  `sale_price` DECIMAL(10,2) NOT NULL,
  `stock`      INT           NOT NULL DEFAULT 0,
  `min_stock`  INT           NOT NULL DEFAULT 5,
  `active`     TINYINT(1)    NOT NULL DEFAULT 1,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_products_barcode` (`barcode`),
  CONSTRAINT `chk_products_stock` CHECK (`stock` >= 0)
) ENGINE=InnoDB;

CREATE TABLE `sales` (
  `id`             INT           NOT NULL AUTO_INCREMENT,
  `sale_date`      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `user_id`        INT           NOT NULL,
  `total`          DECIMAL(12,2) NOT NULL,
  `payment_method` VARCHAR(20)   NOT NULL DEFAULT 'Efectivo',
  `amount_paid`    DECIMAL(12,2) DEFAULT NULL,
  `change_given`   DECIMAL(12,2) DEFAULT NULL,
  `status`         VARCHAR(12)   NOT NULL DEFAULT 'Pagada',
  PRIMARY KEY (`id`),
  KEY `idx_sales_date` (`sale_date`),
  CONSTRAINT `fk_sales_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON UPDATE CASCADE,
  CONSTRAINT `chk_sales_status` CHECK (`status` IN ('Pagada', 'Cancelada'))
) ENGINE=InnoDB;

CREATE TABLE `sale_details` (
  `id`         INT           NOT NULL AUTO_INCREMENT,
  `sale_id`    INT           NOT NULL,
  `product_id` INT           NOT NULL,
  `quantity`   INT           NOT NULL,
  `price`      DECIMAL(10,2) NOT NULL,
  `cost`       DECIMAL(10,2) NOT NULL DEFAULT 0.00,
  `subtotal`   DECIMAL(12,2) NOT NULL,
  PRIMARY KEY (`id`),
  CONSTRAINT `fk_sd_sale` FOREIGN KEY (`sale_id`) REFERENCES `sales` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_sd_product` FOREIGN KEY (`product_id`) REFERENCES `products` (`id`) ON UPDATE CASCADE,
  CONSTRAINT `chk_sd_quantity` CHECK (`quantity` > 0)
) ENGINE=InnoDB;

CREATE TABLE `cash_cuts` (
  `id`             INT           NOT NULL AUTO_INCREMENT,
  `cut_date`       DATE          NOT NULL,
  `user_id`        INT           NOT NULL,
  `opening_cash`   DECIMAL(12,2) NOT NULL DEFAULT 0.00,
  `cash_total`     DECIMAL(12,2) NOT NULL DEFAULT 0.00,
  `card_total`     DECIMAL(12,2) NOT NULL DEFAULT 0.00,
  `transfer_total` DECIMAL(12,2) NOT NULL DEFAULT 0.00,
  `grand_total`    DECIMAL(12,2) NOT NULL DEFAULT 0.00,
  `created`        DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  CONSTRAINT `fk_cuts_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON UPDATE CASCADE
) ENGINE=InnoDB;

-- =====================================================================
-- Datos iniciales
-- =====================================================================
INSERT INTO `settings` (`skey`, `svalue`) VALUES
  ('business.name', 'Mi Gimnasio'),
  ('business.address', 'Av. Principal 123, Centro'),
  ('business.phone', ''),
  ('business.rfc', ''),
  ('ticket.footer', '¡Gracias por entrenar con nosotros!'),
  ('ticket.paper_mm', '80'),
  ('ticket.iva_percent', '0'),
  ('inventory.min_stock', '5'),
  ('gym.expiry_warning_days', '5');

-- Contraseñas iniciales: admin123 y recepcion123 (cifradas con PBKDF2)
INSERT INTO `users` (`id`, `full_name`, `username`, `password`, `role`) VALUES
  (1, 'Administrador', 'admin', 'pbkdf2$120000$a0ZUbegG+x7Za6VceR4u4w==$F7ZntflBlXbqPfst6ZshjILZpDVyoKmu4KDCj9G22mM=', 'Administrador'),
  (2, 'Recepción', 'recepcion', 'pbkdf2$120000$ABSnIrhFzf9dPsRg67FEUA==$qdAuvm/klSkwLSGFPapASOT3alsSnNXgDcmDCTgT1vw=', 'Recepcionista');

INSERT INTO `plans` (`id`, `name`, `duration_days`, `price`, `description`) VALUES
  (1, 'Visita', 1, 60.00, 'Acceso por un día'),
  (2, 'Semana', 7, 180.00, 'Acceso libre por 7 días'),
  (3, 'Mensualidad', 30, 450.00, 'Acceso libre por 30 días'),
  (4, 'Estudiante mensual', 30, 380.00, 'Con credencial de estudiante vigente'),
  (5, 'Trimestre', 90, 1200.00, '3 meses con precio preferente'),
  (6, 'Anualidad', 365, 4200.00, '12 meses, el mejor precio');

INSERT INTO `members` (`id`, `full_name`, `phone`, `email`, `birth_date`, `emergency_contact`) VALUES
  (1001, 'Carlos Ramírez Soto', '4271112233', 'carlos.ramirez@correo.com', '1995-04-18', 'Ana Soto 4275556677'),
  (1002, 'Fernanda Torres Luna', '4272223344', 'fer.torres@correo.com', '1999-09-02', 'Luis Torres 4278889900'),
  (1003, 'Jorge Méndez Ruiz', '4273334455', NULL, '1988-12-11', NULL);

-- Membresías de ejemplo relativas a hoy: una vigente, una por vencer y una vencida
INSERT INTO `memberships` (`member_id`, `plan_id`, `start_date`, `end_date`, `price`, `payment_method`, `amount_paid`, `change_given`, `user_id`, `created`) VALUES
  (1001, 3, CURDATE() - INTERVAL 10 DAY, CURDATE() + INTERVAL 19 DAY, 450.00, 'Efectivo', 500.00, 50.00, 1, NOW() - INTERVAL 10 DAY),
  (1002, 3, CURDATE() - INTERVAL 27 DAY, CURDATE() + INTERVAL 2 DAY, 450.00, 'Tarjeta', 450.00, 0.00, 1, NOW() - INTERVAL 27 DAY),
  (1003, 2, CURDATE() - INTERVAL 20 DAY, CURDATE() - INTERVAL 14 DAY, 180.00, 'Efectivo', 200.00, 20.00, 1, NOW() - INTERVAL 20 DAY);

INSERT INTO `products` (`barcode`, `name`, `cost_price`, `sale_price`, `stock`, `min_stock`) VALUES
  ('7501055363278', 'Agua natural 1 L', 7.00, 15.00, 40, 12),
  ('7501055365555', 'Bebida isotónica 600 ml', 14.00, 25.00, 24, 8),
  ('7509876543210', 'Proteína en sobre 30 g', 28.00, 45.00, 15, 5),
  ('7501234500011', 'Barra de proteína', 18.00, 30.00, 20, 6),
  ('7501234500028', 'Toalla deportiva', 60.00, 110.00, 4, 3);
