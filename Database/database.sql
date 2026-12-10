-- Library Management System database schema
-- MySQL 8.0+

CREATE DATABASE IF NOT EXISTS `quan_ly_thu_vien`
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE `quan_ly_thu_vien`;

CREATE TABLE IF NOT EXISTS `role` (
  `role_id` VARCHAR(30) NOT NULL,
  `role_name` VARCHAR(30) NOT NULL,
  `description` VARCHAR(255) NULL DEFAULT NULL,
  PRIMARY KEY (`role_id`),
  UNIQUE KEY `uq_role_role_name` (`role_name`)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS `user` (
  `user_id` VARCHAR(30) NOT NULL,
  `role_id` VARCHAR(30) NOT NULL,
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `username` VARCHAR(50) NOT NULL,
  `email` VARCHAR(255) NOT NULL,
  `password_hash` VARCHAR(255) NOT NULL,
  `full_name` VARCHAR(150) NULL DEFAULT NULL,
  `phone` VARCHAR(10) NULL DEFAULT NULL,
  `status` ENUM('active', 'restricted', 'locked') NOT NULL DEFAULT 'active',
  PRIMARY KEY (`user_id`),
  UNIQUE KEY `uq_users_username` (`username`),
  UNIQUE KEY `uq_users_email` (`email`),
  UNIQUE KEY `uq_users_phone` (`phone`),
  KEY `idx_users_role` (`role_id`),
  CONSTRAINT `fk_users_role`
    FOREIGN KEY (`role_id`) REFERENCES `role` (`role_id`)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS `user_notification` (
  `notification_id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `recipient_user_id` VARCHAR(30) NOT NULL,
  `message` TEXT NOT NULL,
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `read_at` DATETIME NULL DEFAULT NULL,
  PRIMARY KEY (`notification_id`),
  KEY `idx_user_notification_recipient_unread`
    (`recipient_user_id`, `read_at`, `created_at`),
  CONSTRAINT `fk_user_notification_recipient`
    FOREIGN KEY (`recipient_user_id`) REFERENCES `user` (`user_id`) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS `password_reset_token` (
  `reset_token_id` VARCHAR(30) NOT NULL,
  `user_id` VARCHAR(30) NOT NULL,
  `token_hash` CHAR(64) NOT NULL,
  `expires_at` DATETIME NOT NULL,
  `used_at` DATETIME NULL DEFAULT NULL,
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`reset_token_id`),
  UNIQUE KEY `uq_reset_tokens_hash` (`token_hash`),
  KEY `idx_reset_tokens_user` (`user_id`),
  CONSTRAINT `fk_reset_tokens_user`
    FOREIGN KEY (`user_id`) REFERENCES `user` (`user_id`) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS `manager` (
  `user_id` VARCHAR(30) NOT NULL,
  `employee_code` VARCHAR(30) NULL DEFAULT NULL,
  `office_location` VARCHAR(100) NULL DEFAULT NULL,
  `appointed_at` DATE NULL DEFAULT NULL,
  PRIMARY KEY (`user_id`),
  UNIQUE KEY `uq_manager_employee_code` (`employee_code`),
  CONSTRAINT `fk_managers_user`
    FOREIGN KEY (`user_id`) REFERENCES `user` (`user_id`) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS `librarian` (
  `user_id` VARCHAR(30) NOT NULL,
  `warehouse_code` VARCHAR(30) NULL DEFAULT NULL,
  `work_shift` VARCHAR(30) NULL DEFAULT NULL,
  PRIMARY KEY (`user_id`),
  CONSTRAINT `fk_librarians_user`
    FOREIGN KEY (`user_id`) REFERENCES `user` (`user_id`) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS `reader` (
  `user_id` VARCHAR(30) NOT NULL,
  `date_of_birth` DATE NULL DEFAULT NULL,
  `citizen_id` VARCHAR(20) NULL DEFAULT NULL,
  PRIMARY KEY (`user_id`),
  UNIQUE KEY `uq_readers_citizen_id` (`citizen_id`),
  CONSTRAINT `fk_readers_user`
    FOREIGN KEY (`user_id`) REFERENCES `user` (`user_id`) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS `overdue_reader_restriction` (
  `reader_id` VARCHAR(30) NOT NULL,
  `previous_status` ENUM('active', 'restricted', 'locked') NOT NULL,
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`reader_id`),
  CONSTRAINT `fk_overdue_reader_restriction_reader`
    FOREIGN KEY (`reader_id`) REFERENCES `reader` (`user_id`) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS `subscription_plan` (
  `plan_id` VARCHAR(10) NOT NULL,
  `plan_name` VARCHAR(50) NOT NULL,
  `duration_months` TINYINT UNSIGNED NOT NULL,
  `is_active` TINYINT(1) NOT NULL DEFAULT 1,
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`plan_id`),
  UNIQUE KEY `uq_subscription_plan_name` (`plan_name`)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS `reader_subscription` (
  `subscription_id` VARCHAR(30) NOT NULL,
  `reader_id` VARCHAR(30) NOT NULL,
  `plan_id` VARCHAR(10) NOT NULL,
  `started_at` DATETIME NOT NULL,
  `expires_at` DATETIME NOT NULL,
  `subscription_status` ENUM('active', 'cancelled') NOT NULL DEFAULT 'active',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`subscription_id`),
  KEY `idx_reader_subscription_reader_period` (`reader_id`, `started_at`, `expires_at`),
  KEY `idx_reader_subscription_plan` (`plan_id`),
  CONSTRAINT `fk_reader_subscriptions_reader`
    FOREIGN KEY (`reader_id`) REFERENCES `reader` (`user_id`) ON DELETE RESTRICT,
  CONSTRAINT `fk_reader_subscriptions_plan`
    FOREIGN KEY (`plan_id`) REFERENCES `subscription_plan` (`plan_id`) ON DELETE RESTRICT
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS `audit_log` (
  `log_id` VARCHAR(10) NOT NULL,
  `actor_user_id` VARCHAR(30) NULL DEFAULT NULL,
  `action` VARCHAR(100) NOT NULL,
  `entity_type` VARCHAR(50) NOT NULL,
  `entity_id` VARCHAR(64) NULL DEFAULT NULL,
  `reason` TEXT NULL DEFAULT NULL,
  `old_value` JSON NULL DEFAULT NULL,
  `new_value` JSON NULL DEFAULT NULL,
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`log_id`),
  KEY `idx_audit_entity` (`entity_type`, `entity_id`),
  KEY `idx_audit_actor_date` (`actor_user_id`, `created_at`),
  CONSTRAINT `fk_audit_actor`
    FOREIGN KEY (`actor_user_id`) REFERENCES `user` (`user_id`) ON DELETE SET NULL
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS `author` (
  `author_id` VARCHAR(10) NOT NULL,
  `author_name` VARCHAR(150) NOT NULL,
  PRIMARY KEY (`author_id`),
  UNIQUE KEY `uq_author_name` (`author_name`)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS `category` (
  `category_id` VARCHAR(10) NOT NULL,
  `category_name` VARCHAR(100) NOT NULL,
  PRIMARY KEY (`category_id`),
  UNIQUE KEY `uq_category_name` (`category_name`)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS `publisher` (
  `publisher_id` VARCHAR(50) NOT NULL,
  `publisher_name` VARCHAR(150) NOT NULL,
  PRIMARY KEY (`publisher_id`),
  UNIQUE KEY `uq_publisher_name` (`publisher_name`)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS `book` (
  `book_id` VARCHAR(20) NOT NULL,
  `title` VARCHAR(255) NOT NULL,
  `category_id` VARCHAR(10) NULL DEFAULT NULL,
  `secondary_category_id` VARCHAR(10) NULL DEFAULT NULL,
  `publisher_id` VARCHAR(50) NULL DEFAULT NULL,
  `publication_year` SMALLINT UNSIGNED NULL DEFAULT NULL,
  `min_reader_age` TINYINT UNSIGNED NOT NULL DEFAULT 0,
  `available_copies` INT UNSIGNED NOT NULL DEFAULT 0
    COMMENT 'Number of available copies not currently borrowed',
  `status` ENUM('active', 'inactive') NOT NULL DEFAULT 'active',
  `description` TEXT NULL DEFAULT NULL,
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`book_id`),
  UNIQUE KEY `uq_book_title` (`title`),
  KEY `idx_book_category` (`category_id`),
  KEY `idx_book_secondary_category` (`secondary_category_id`),
  KEY `idx_book_publisher` (`publisher_id`),
  CONSTRAINT `fk_books_category`
    FOREIGN KEY (`category_id`) REFERENCES `category` (`category_id`) ON DELETE RESTRICT,
  CONSTRAINT `fk_books_secondary_category`
    FOREIGN KEY (`secondary_category_id`) REFERENCES `category` (`category_id`) ON DELETE RESTRICT,
  CONSTRAINT `fk_books_publisher`
    FOREIGN KEY (`publisher_id`) REFERENCES `publisher` (`publisher_id`) ON DELETE SET NULL,
  CONSTRAINT `chk_books_categories_different`
    CHECK (`secondary_category_id` IS NULL OR
           (`category_id` IS NOT NULL AND `secondary_category_id` <> `category_id`))
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS `book_author` (
  `book_id` VARCHAR(20) NOT NULL,
  `author_id` VARCHAR(10) NOT NULL,
  PRIMARY KEY (`book_id`, `author_id`),
  KEY `idx_book_author_author` (`author_id`),
  CONSTRAINT `fk_book_author_book`
    FOREIGN KEY (`book_id`) REFERENCES `book` (`book_id`) ON DELETE CASCADE,
  CONSTRAINT `fk_book_author_author`
    FOREIGN KEY (`author_id`) REFERENCES `author` (`author_id`) ON DELETE RESTRICT
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS `book_copy` (
  `copy_id` VARCHAR(5) NOT NULL,
  `book_id` VARCHAR(20) NOT NULL,
  `copy_code` VARCHAR(50) NOT NULL,
  `copy_status` ENUM('available', 'pending', 'reserved', 'borrowed', 'maintenance', 'retired')
    NOT NULL DEFAULT 'available',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`copy_id`),
  UNIQUE KEY `uq_book_copy_code` (`copy_code`),
  KEY `idx_book_copy_book_status` (`book_id`, `copy_status`),
  CONSTRAINT `fk_book_copy_book`
    FOREIGN KEY (`book_id`) REFERENCES `book` (`book_id`) ON DELETE RESTRICT
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS `borrow_slip` (
  `slip_id` VARCHAR(30) NOT NULL,
  `reader_id` VARCHAR(30) NOT NULL,
  `review_by` VARCHAR(30) NULL DEFAULT NULL COMMENT 'Librarian who reviewed the request',
  `requested_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `borrowed_at` DATETIME NULL DEFAULT NULL COMMENT 'Scheduled borrow date selected by reader',
  `slip_status` ENUM('pending', 'approved', 'borrowed', 'returned', 'reject', 'overdue', 'never_returned')  
    NOT NULL DEFAULT 'pending',
  `note` VARCHAR(500) NULL DEFAULT NULL,
  PRIMARY KEY (`slip_id`),
  KEY `idx_borrow_slip_reviewer` (`review_by`),
  KEY `idx_borrow_slip_reader_date` (`reader_id`, `borrowed_at`),
  KEY `idx_borrow_slip_status` (`slip_status`),
  CONSTRAINT `fk_borrow_slip_reader`
    FOREIGN KEY (`reader_id`) REFERENCES `reader` (`user_id`) ON DELETE RESTRICT,
  CONSTRAINT `fk_borrow_slip_reviewer`
    FOREIGN KEY (`review_by`) REFERENCES `user` (`user_id`) ON DELETE SET NULL
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS `borrow_detail` (
  `detail_id` VARCHAR(30) NOT NULL,
  `slip_id` VARCHAR(30) NOT NULL,
  `copy_id` VARCHAR(5) NOT NULL,
  `due_at` DATETIME NULL DEFAULT NULL,
  `renewal_count` TINYINT UNSIGNED NOT NULL DEFAULT 0,
  `returned_at` DATETIME NULL DEFAULT NULL,
  `return_condition` ENUM('good', 'damaged', 'lost') NULL DEFAULT NULL,
  `return_confirmed_by` VARCHAR(30) NULL DEFAULT NULL,
  `note` VARCHAR(500) NULL DEFAULT NULL,
  PRIMARY KEY (`detail_id`),
  KEY `idx_borrow_detail_returner` (`return_confirmed_by`),
  KEY `idx_borrow_detail_copy_returned` (`copy_id`, `returned_at`),
  KEY `idx_borrow_detail_due_returned` (`due_at`, `returned_at`),
  KEY `idx_borrow_detail_slip` (`slip_id`),
  CONSTRAINT `fk_borrow_detail_copy`
    FOREIGN KEY (`copy_id`) REFERENCES `book_copy` (`copy_id`) ON DELETE RESTRICT,
  CONSTRAINT `fk_borrow_detail_returner`
    FOREIGN KEY (`return_confirmed_by`) REFERENCES `user` (`user_id`) ON DELETE SET NULL,
  CONSTRAINT `fk_borrow_detail_slip`
    FOREIGN KEY (`slip_id`) REFERENCES `borrow_slip` (`slip_id`) ON DELETE RESTRICT
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS `renewal_request` (
  `request_id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `detail_id` VARCHAR(30) NOT NULL,
  `slip_id` VARCHAR(30) NOT NULL,
  `copy_id` VARCHAR(5) NOT NULL,
  `reader_id` VARCHAR(30) NOT NULL,
  `requested_by` VARCHAR(30) NOT NULL,
  `extension_days` INT UNSIGNED NOT NULL,
  `request_status` ENUM('pending', 'approved', 'reject') NOT NULL DEFAULT 'pending',
  `decision_note` VARCHAR(500) NULL DEFAULT NULL,
  `requested_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `decided_by` VARCHAR(30) NULL DEFAULT NULL,
  `decided_at` DATETIME NULL DEFAULT NULL,
  PRIMARY KEY (`request_id`),
  KEY `idx_renewal_request_status` (`request_status`, `requested_at`),
  KEY `idx_renewal_request_detail` (`detail_id`, `request_status`),
  KEY `idx_renewal_request_slip` (`slip_id`),
  KEY `idx_renewal_request_copy` (`copy_id`),
  CONSTRAINT `fk_renewal_request_detail`
    FOREIGN KEY (`detail_id`) REFERENCES `borrow_detail` (`detail_id`) ON DELETE RESTRICT,
  CONSTRAINT `fk_renewal_request_slip`
    FOREIGN KEY (`slip_id`) REFERENCES `borrow_slip` (`slip_id`) ON DELETE RESTRICT,
  CONSTRAINT `fk_renewal_request_copy`
    FOREIGN KEY (`copy_id`) REFERENCES `book_copy` (`copy_id`) ON DELETE RESTRICT,
  CONSTRAINT `fk_renewal_request_reader`
    FOREIGN KEY (`reader_id`) REFERENCES `reader` (`user_id`) ON DELETE RESTRICT,
  CONSTRAINT `fk_renewal_request_requester`
    FOREIGN KEY (`requested_by`) REFERENCES `user` (`user_id`) ON DELETE RESTRICT,
  CONSTRAINT `fk_renewal_request_decider`
    FOREIGN KEY (`decided_by`) REFERENCES `user` (`user_id`) ON DELETE SET NULL
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS `borrowing_rule` (
  `rule_id` VARCHAR(5) NOT NULL,
  `rule_name` VARCHAR(100) NOT NULL,
  `reader_type` ENUM('regular', 'subscriber') NOT NULL,
  `max_books` INT UNSIGNED NOT NULL DEFAULT 5,
  `loan_days` INT UNSIGNED NOT NULL DEFAULT 14,
  `max_renewals` TINYINT UNSIGNED NOT NULL,
  `max_renewal_days` TINYINT UNSIGNED NOT NULL,
  `is_active` TINYINT(1) NOT NULL DEFAULT 1,
  `updated_by` VARCHAR(30) NULL DEFAULT NULL,
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`rule_id`),
  UNIQUE KEY `uq_borrowing_rules_reader_type` (`reader_type`),
  KEY `idx_borrowing_rule_updated_by` (`updated_by`),
  CONSTRAINT `fk_borrowing_rule_librarian`
    FOREIGN KEY (`updated_by`) REFERENCES `librarian` (`user_id`) ON DELETE SET NULL
) ENGINE=InnoDB;

DROP TRIGGER IF EXISTS `trg_book_copy_available_after_insert`;
DROP TRIGGER IF EXISTS `trg_book_copy_available_after_update`;
DROP TRIGGER IF EXISTS `trg_book_copy_available_after_delete`;

DELIMITER $$

CREATE TRIGGER `trg_book_copy_available_after_insert`
AFTER INSERT ON `book_copy`
FOR EACH ROW
BEGIN
  IF NEW.copy_status = 'available' THEN
    UPDATE book
    SET available_copies = available_copies + 1
    WHERE book_id = NEW.book_id;
  END IF;
END$$

CREATE TRIGGER `trg_book_copy_available_after_update`
AFTER UPDATE ON `book_copy`
FOR EACH ROW
BEGIN
  IF OLD.book_id = NEW.book_id THEN
    IF OLD.copy_status = 'available' AND NEW.copy_status <> 'available' THEN
      UPDATE book
      SET available_copies = available_copies - 1
      WHERE book_id = NEW.book_id AND available_copies > 0;
    ELSEIF OLD.copy_status <> 'available' AND NEW.copy_status = 'available' THEN
      UPDATE book
      SET available_copies = available_copies + 1
      WHERE book_id = NEW.book_id;
    END IF;
  ELSE
    IF OLD.copy_status = 'available' THEN
      UPDATE book
      SET available_copies = available_copies - 1
      WHERE book_id = OLD.book_id AND available_copies > 0;
    END IF;
    IF NEW.copy_status = 'available' THEN
      UPDATE book
      SET available_copies = available_copies + 1
      WHERE book_id = NEW.book_id;
    END IF;
  END IF;
END$$

CREATE TRIGGER `trg_book_copy_available_after_delete`
AFTER DELETE ON `book_copy`
FOR EACH ROW
BEGIN
  IF OLD.copy_status = 'available' THEN
    UPDATE book
    SET available_copies = available_copies - 1
    WHERE book_id = OLD.book_id AND available_copies > 0;
  END IF;
END$$

DELIMITER ;