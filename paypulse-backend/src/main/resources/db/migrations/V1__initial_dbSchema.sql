-- MySQL dump 10.13  Distrib 8.4.10, for Win64 (x86_64)
--
-- Host: localhost    Database: pay_pulse
-- ------------------------------------------------------
-- Server version	8.4.10

/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!50503 SET NAMES utf8mb4 */;
/*!40103 SET @OLD_TIME_ZONE=@@TIME_ZONE */;
/*!40103 SET TIME_ZONE='+00:00' */;
/*!40014 SET @OLD_UNIQUE_CHECKS=@@UNIQUE_CHECKS, UNIQUE_CHECKS=0 */;
/*!40014 SET @OLD_FOREIGN_KEY_CHECKS=@@FOREIGN_KEY_CHECKS, FOREIGN_KEY_CHECKS=0 */;
/*!40101 SET @OLD_SQL_MODE=@@SQL_MODE, SQL_MODE='NO_AUTO_VALUE_ON_ZERO' */;
/*!40111 SET @OLD_SQL_NOTES=@@SQL_NOTES, SQL_NOTES=0 */;

--
-- Table structure for table `account`
--

/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `account` (
  `id` binary(16) NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `display_name` varchar(100) NOT NULL,
  `email` varchar(255) NOT NULL,
  `email_verified` bit(1) NOT NULL,
  `handle` varchar(255) NOT NULL,
  `password_hash` varchar(255) NOT NULL,
  `status` enum('ACTIVE','CLOSED','SUSPENDED') DEFAULT NULL,
  `updated_at` datetime(6) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UKq0uja26qgu1atulenwup9rxyr` (`email`),
  UNIQUE KEY `UK4u6oerdl8ydb428ldoqiu1ced` (`handle`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `account_roles`
--

/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `account_roles` (
  `account_id` binary(16) NOT NULL,
  `role_id` bigint NOT NULL,
  PRIMARY KEY (`account_id`,`role_id`),
  KEY `FK6r8nxkn3hctohyllteivfr5hy` (`role_id`),
  CONSTRAINT `FK6r8nxkn3hctohyllteivfr5hy` FOREIGN KEY (`role_id`) REFERENCES `roles` (`id`),
  CONSTRAINT `FKtp61eta5i06bug3w1qr6286uf` FOREIGN KEY (`account_id`) REFERENCES `account` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `audit_log`
--

/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `audit_log` (
  `id` binary(16) NOT NULL,
  `action` varchar(100) NOT NULL,
  `actor_id` binary(16) DEFAULT NULL,
  `actor_type` enum('ACCOUNT','MERCHANT','SYSTEM') NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `details` text,
  `ip_address` varchar(45) DEFAULT NULL,
  `resource_id` binary(16) DEFAULT NULL,
  `resource_type` varchar(50) NOT NULL,
  `successful` bit(1) NOT NULL,
  `trace_id` varchar(64) DEFAULT NULL,
  `user_agent` varchar(500) DEFAULT NULL,
  `actor_account_id` binary(16) DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_audit_actor_created` (`actor_account_id`,`created_at`),
  KEY `idx_audit_resource` (`resource_type`,`resource_id`),
  KEY `idx_audit_trace` (`trace_id`),
  CONSTRAINT `FK2qvqph34maj4htpt5na0w6cs4` FOREIGN KEY (`actor_account_id`) REFERENCES `account` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `auth_identities`
--

/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `auth_identities` (
  `id` binary(16) NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `provider` enum('GITHUB','GOOGLE') NOT NULL,
  `provider_user_id` varchar(255) NOT NULL,
  `account_id` binary(16) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_provider_identity` (`provider`,`provider_user_id`),
  UNIQUE KEY `uk_account_provider` (`account_id`,`provider`),
  CONSTRAINT `FKsb3v6y0drhsx8hhjw99dk8pgu` FOREIGN KEY (`account_id`) REFERENCES `account` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `delivery_attempts`
--

/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `delivery_attempts` (
  `id` binary(16) NOT NULL,
  `attempt_number` int NOT NULL,
  `attempted_at` datetime(6) DEFAULT NULL,
  `completed_at` datetime(6) DEFAULT NULL,
  `created_at` datetime(6) NOT NULL,
  `error_message` varchar(500) DEFAULT NULL,
  `http_status` int DEFAULT NULL,
  `lease_token` binary(16) DEFAULT NULL,
  `lease_until` datetime(6) DEFAULT NULL,
  `next_attempt_at` datetime(6) NOT NULL,
  `processing_started_at` datetime(6) DEFAULT NULL,
  `status` enum('FAILED','PENDING','PROCESSING','SUCCESS') NOT NULL,
  `updated_at` datetime(6) NOT NULL,
  `version` bigint NOT NULL,
  `outbox_event_id` binary(16) NOT NULL,
  `webhook_destination_id` binary(16) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_delivery_event_destination_attempt` (`outbox_event_id`,`webhook_destination_id`,`attempt_number`),
  KEY `idx_delivery_status_next_attempt` (`status`,`next_attempt_at`),
  KEY `idx_delivery_status_lease` (`status`,`lease_until`),
  KEY `FKkqcs6x3b0gbucc9mrllt0u3o0` (`webhook_destination_id`),
  CONSTRAINT `FK43rar4bv6j4mycd1g43hb9hx8` FOREIGN KEY (`outbox_event_id`) REFERENCES `outbox_events` (`id`),
  CONSTRAINT `FKkqcs6x3b0gbucc9mrllt0u3o0` FOREIGN KEY (`webhook_destination_id`) REFERENCES `webhook_destinations` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `entries`
--

/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `entries` (
  `id` binary(16) NOT NULL,
  `amount` decimal(19,2) NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `direction` enum('CREDIT','DEBIT') NOT NULL,
  `line_number` int NOT NULL,
  `journal_id` binary(16) NOT NULL,
  `ledger_account_id` binary(16) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_entry_journal_line` (`journal_id`,`line_number`),
  KEY `idx_entry_ledger_created` (`ledger_account_id`,`created_at`),
  KEY `idx_entry_journal` (`journal_id`),
  CONSTRAINT `FKgjo9iqdqyfp2bfjnbc606rkey` FOREIGN KEY (`ledger_account_id`) REFERENCES `ledger_accounts` (`id`),
  CONSTRAINT `FKlosffjsd0hrtadynq0whiyqjy` FOREIGN KEY (`journal_id`) REFERENCES `journals` (`id`),
  CONSTRAINT `entries_chk_1` CHECK ((`amount` > 0))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `funding`
--

/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `funding` (
  `id` binary(16) NOT NULL,
  `amount` decimal(19,2) NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `currency` varchar(3) NOT NULL,
  `reference_id` varchar(100) DEFAULT NULL,
  `status` enum('FAILED','PENDING','SUCCESS') NOT NULL,
  `transaction_id` varchar(40) NOT NULL,
  `updated_at` datetime(6) NOT NULL,
  `version` bigint NOT NULL,
  `journal_id` binary(16) DEFAULT NULL,
  `wallet_id` binary(16) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UK7t8wv05stsnwbxwx6062vy4p0` (`transaction_id`),
  UNIQUE KEY `UK5872o6cde45ohekibunvv9o2x` (`reference_id`),
  UNIQUE KEY `UKmp8fgrg6xlhyg3ibxfj5vc39x` (`journal_id`),
  KEY `idx_funding_wallet_created` (`wallet_id`,`created_at`),
  CONSTRAINT `FKjne08urqni3e1n57dqypoy3l9` FOREIGN KEY (`journal_id`) REFERENCES `journals` (`id`),
  CONSTRAINT `FKltpfgmcek3t7xmr7b94sf7r9x` FOREIGN KEY (`wallet_id`) REFERENCES `wallets` (`id`),
  CONSTRAINT `funding_chk_1` CHECK ((`amount` > 0))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `journals`
--

/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `journals` (
  `id` binary(16) NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `currency` varchar(3) NOT NULL,
  `description` varchar(255) DEFAULT NULL,
  `reference_id` binary(16) NOT NULL,
  `reference_type` enum('FUNDING','PAYMENT','REFUND','REVERSAL','TRANSFER') NOT NULL,
  `reversal_of_id` binary(16) DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_journal_reference` (`reference_type`,`reference_id`),
  KEY `FKotlsqidjat3ifjnqqcqy2dwq7` (`reversal_of_id`),
  CONSTRAINT `FKotlsqidjat3ifjnqqcqy2dwq7` FOREIGN KEY (`reversal_of_id`) REFERENCES `journals` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `ledger_accounts`
--

/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `ledger_accounts` (
  `id` binary(16) NOT NULL,
  `account_code` varchar(100) NOT NULL,
  `account_type` enum('ASSET','EQUITY','EXPENSE','LIABILITY','REVENUE') NOT NULL,
  `active` bit(1) NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `currency` varchar(3) NOT NULL,
  `name` varchar(150) NOT NULL,
  `wallet_id` binary(16) DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UK7r9vwiwnb0olka6n4alspjaxv` (`account_code`),
  UNIQUE KEY `UKitu8pyuknxog8bpgl97sto2u4` (`wallet_id`),
  CONSTRAINT `FKcft10j32md4gjonio6slug0ia` FOREIGN KEY (`wallet_id`) REFERENCES `wallets` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `merchant_keys`
--

/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `merchant_keys` (
  `id` binary(16) NOT NULL,
  `active` bit(1) NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `expires_at` datetime(6) DEFAULT NULL,
  `key_hash` varchar(255) NOT NULL,
  `key_prefix` varchar(255) NOT NULL,
  `revoked_at` datetime(6) DEFAULT NULL,
  `scope` enum('FULL_ACCESS','PAYMENT_WRITE','READ_ONLY') NOT NULL,
  `merchant_id` binary(16) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UKm0uofa5svep3sog7wo2p2io1h` (`key_hash`),
  KEY `FK2yvn604dodri3gyw7rqfx7438` (`merchant_id`),
  CONSTRAINT `FK2yvn604dodri3gyw7rqfx7438` FOREIGN KEY (`merchant_id`) REFERENCES `merchants` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `merchants`
--

/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `merchants` (
  `id` binary(16) NOT NULL,
  `auto_refund_enabled` bit(1) NOT NULL,
  `business_name` varchar(255) NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `status` enum('ACTIVE','CLOSED','SUSPENDED') NOT NULL,
  `updated_at` datetime(6) NOT NULL,
  `account_id` binary(16) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UKtrtmpooth9q0r9v3ful09uoqx` (`account_id`),
  CONSTRAINT `FK3endq8dllf769f65uuhk352ce` FOREIGN KEY (`account_id`) REFERENCES `account` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `orders`
--

/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `orders` (
  `id` binary(16) NOT NULL,
  `amount` decimal(19,2) NOT NULL,
  `checkout_token_digest` varchar(64) NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `currency` varchar(3) NOT NULL,
  `description` varchar(255) DEFAULT NULL,
  `expires_at` datetime(6) NOT NULL,
  `merchant_order_id` varchar(100) NOT NULL,
  `status` enum('CANCELLED','CREATED','EXPIRED','PAID') NOT NULL,
  `updated_at` datetime(6) NOT NULL,
  `version` bigint NOT NULL,
  `merchant_id` binary(16) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_merchant_order` (`merchant_id`,`merchant_order_id`),
  UNIQUE KEY `UK24sjrj8jlo99q5bfyvkrajwtj` (`checkout_token_digest`),
  KEY `idx_order_merchant_created` (`merchant_id`,`created_at`),
  KEY `idx_order_status_expiry` (`status`,`expires_at`),
  CONSTRAINT `FKtqvpn5gy0ajx8fip3deoidfxd` FOREIGN KEY (`merchant_id`) REFERENCES `merchants` (`id`),
  CONSTRAINT `orders_chk_1` CHECK ((`amount` > 0))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `outbox_events`
--

/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `outbox_events` (
  `id` binary(16) NOT NULL,
  `aggregate_id` binary(16) NOT NULL,
  `aggregate_type` varchar(50) NOT NULL,
  `attempt_count` int NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `event_type` varchar(100) NOT NULL,
  `last_error` varchar(500) DEFAULT NULL,
  `lease_token` binary(16) DEFAULT NULL,
  `lease_until` datetime(6) DEFAULT NULL,
  `next_attempt_at` datetime(6) NOT NULL,
  `payload` text NOT NULL,
  `processed_at` datetime(6) DEFAULT NULL,
  `processing_started_at` datetime(6) DEFAULT NULL,
  `status` enum('FAILED','PENDING','PROCESSED','PROCESSING') NOT NULL,
  `updated_at` datetime(6) NOT NULL,
  `version` bigint NOT NULL,
  `merchant_id` binary(16) DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_outbox_status_next_attempt` (`status`,`next_attempt_at`),
  KEY `idx_outbox_aggregate` (`aggregate_type`,`aggregate_id`),
  KEY `idx_outbox_status_lease` (`status`,`lease_until`),
  KEY `FKq7woy32birlrv0qpuqhtya3h8` (`merchant_id`),
  CONSTRAINT `FKq7woy32birlrv0qpuqhtya3h8` FOREIGN KEY (`merchant_id`) REFERENCES `merchants` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `payment_attempts`
--

/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `payment_attempts` (
  `id` binary(16) NOT NULL,
  `amount` decimal(19,2) NOT NULL,
  `completed_at` datetime(6) DEFAULT NULL,
  `created_at` datetime(6) NOT NULL,
  `currency` varchar(3) NOT NULL,
  `failure_reason` varchar(255) DEFAULT NULL,
  `status` enum('FAILED','PENDING','SUCCESS') NOT NULL,
  `transaction_id` varchar(40) NOT NULL,
  `updated_at` datetime(6) NOT NULL,
  `version` bigint NOT NULL,
  `journal_id` binary(16) DEFAULT NULL,
  `order_id` binary(16) NOT NULL,
  `payer_wallet_id` binary(16) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UKhnw17hdbvwkfu6o3e2e5icksw` (`transaction_id`),
  UNIQUE KEY `UK9nwtt07pf810lecyxoraqmuey` (`journal_id`),
  KEY `idx_payment_order_created` (`order_id`,`created_at`),
  KEY `idx_payment_wallet_created` (`payer_wallet_id`,`created_at`),
  CONSTRAINT `FK2wben1kb32nctaj559vaqrjs6` FOREIGN KEY (`payer_wallet_id`) REFERENCES `wallets` (`id`),
  CONSTRAINT `FKabhfnqfgbptpmwu053ghkskmk` FOREIGN KEY (`journal_id`) REFERENCES `journals` (`id`),
  CONSTRAINT `FKkgs2arrxop1qax0kjc0a7gx7n` FOREIGN KEY (`order_id`) REFERENCES `orders` (`id`),
  CONSTRAINT `payment_attempts_chk_1` CHECK ((`amount` > 0))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `refresh_tokens`
--

/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `refresh_tokens` (
  `id` binary(16) NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `expires_at` datetime(6) NOT NULL,
  `family_id` binary(16) NOT NULL,
  `revoked` bit(1) NOT NULL,
  `revoked_at` datetime(6) DEFAULT NULL,
  `token_hash` varchar(64) NOT NULL,
  `used_at` datetime(6) DEFAULT NULL,
  `version` bigint NOT NULL,
  `account_id` binary(16) NOT NULL,
  `replaced_by_id` binary(16) DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UKo2mlirhldriil2y7krapq4frt` (`token_hash`),
  UNIQUE KEY `UKhkcrwjlidmbl0101irup9g8x5` (`replaced_by_id`),
  KEY `idx_refresh_account` (`account_id`),
  KEY `idx_refresh_family` (`family_id`),
  KEY `idx_refresh_expiry` (`expires_at`),
  CONSTRAINT `FK8a2vdihir1pbbwheen8agt357` FOREIGN KEY (`account_id`) REFERENCES `account` (`id`),
  CONSTRAINT `FK8t7pumj9jua4tpa6bdr0kuxsi` FOREIGN KEY (`replaced_by_id`) REFERENCES `refresh_tokens` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `refunds`
--

/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `refunds` (
  `id` binary(16) NOT NULL,
  `amount` decimal(19,2) NOT NULL,
  `completed_at` datetime(6) DEFAULT NULL,
  `created_at` datetime(6) NOT NULL,
  `currency` varchar(3) NOT NULL,
  `failure_reason` varchar(255) DEFAULT NULL,
  `next_check_at` datetime(6) DEFAULT NULL,
  `reason` varchar(255) DEFAULT NULL,
  `refund_type` enum('AUTOMATIC','MANUAL') NOT NULL,
  `status` enum('FAILED','PENDING','REJECTED','SUCCESS') NOT NULL,
  `transaction_id` varchar(40) NOT NULL,
  `updated_at` datetime(6) NOT NULL,
  `version` bigint NOT NULL,
  `journal_id` binary(16) DEFAULT NULL,
  `payment_attempt_id` binary(16) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UKptaab51d8o8brb1ux58meedlh` (`transaction_id`),
  UNIQUE KEY `UKinvacy5jb0bm0n22c1gujhi6p` (`journal_id`),
  KEY `idx_refund_payment_created` (`payment_attempt_id`,`created_at`),
  KEY `idx_refund_status_next_check` (`status`,`next_check_at`),
  CONSTRAINT `FKbqrugpk8o88xdh2a3ff270ney` FOREIGN KEY (`journal_id`) REFERENCES `journals` (`id`),
  CONSTRAINT `FKinhprmli37w0rb4mqrkw40tmf` FOREIGN KEY (`payment_attempt_id`) REFERENCES `payment_attempts` (`id`),
  CONSTRAINT `refunds_chk_1` CHECK ((`amount` > 0))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `request_records`
--

/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `request_records` (
  `id` binary(16) NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `expires_at` datetime(6) NOT NULL,
  `idempotency_key` varchar(100) NOT NULL,
  `operation` varchar(100) NOT NULL,
  `principal_id` binary(16) NOT NULL,
  `principal_type` enum('ACCOUNT','MERCHANT','SYSTEM') NOT NULL,
  `request_hash` varchar(64) NOT NULL,
  `response_body` text,
  `response_status` int DEFAULT NULL,
  `status` enum('COMPLETED','FAILED','PROCESSING') NOT NULL,
  `updated_at` datetime(6) NOT NULL,
  `version` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_request_principal_operation_key` (`principal_type`,`principal_id`,`operation`,`idempotency_key`),
  KEY `idx_request_expiry` (`expires_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `roles`
--

/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `roles` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `name` enum('ADMIN','CUSTOMER','MERCHANT') NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UKofx66keruapi6vyqpv6f2or37` (`name`)
) ENGINE=InnoDB AUTO_INCREMENT=4 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `transfers`
--

/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `transfers` (
  `id` binary(16) NOT NULL,
  `amount` decimal(19,2) NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `currency` varchar(3) NOT NULL,
  `description` varchar(255) DEFAULT NULL,
  `status` enum('FAILED','PENDING','SUCCESS') NOT NULL,
  `transaction_id` varchar(40) NOT NULL,
  `updated_at` datetime(6) NOT NULL,
  `version` bigint NOT NULL,
  `journal_id` binary(16) DEFAULT NULL,
  `receiver_wallet_id` binary(16) NOT NULL,
  `sender_wallet_id` binary(16) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UKi7nvugfa6d2aa3x04l0dbwt9w` (`transaction_id`),
  UNIQUE KEY `UK1p4f2e1s6f6wuxruvcrghapxl` (`journal_id`),
  KEY `idx_transfer_sender_created` (`sender_wallet_id`,`created_at`),
  KEY `idx_transfer_receiver_created` (`receiver_wallet_id`,`created_at`),
  CONSTRAINT `FK8yaso9humjh1v2fcy29w03ni5` FOREIGN KEY (`sender_wallet_id`) REFERENCES `wallets` (`id`),
  CONSTRAINT `FKex3xdvn82ke2389eya6u1aieo` FOREIGN KEY (`journal_id`) REFERENCES `journals` (`id`),
  CONSTRAINT `FKokukcne4g3idrnmtl0uo4okgf` FOREIGN KEY (`receiver_wallet_id`) REFERENCES `wallets` (`id`),
  CONSTRAINT `transfers_chk_1` CHECK (((`amount` > 0) and (`sender_wallet_id` <> `receiver_wallet_id`)))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `wallets`
--

/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `wallets` (
  `id` binary(16) NOT NULL,
  `balance` decimal(19,2) NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `currency` varchar(3) NOT NULL,
  `status` enum('ACTIVE','CLOSED','FROZEN') NOT NULL,
  `updated_at` datetime(6) NOT NULL,
  `version` bigint NOT NULL,
  `account_id` binary(16) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UK7vav38qvqr6faxjwqgqqhtkwd` (`account_id`),
  CONSTRAINT `FKm8ea7hyg67kx73dubvyn5lhtd` FOREIGN KEY (`account_id`) REFERENCES `account` (`id`),
  CONSTRAINT `wallets_chk_1` CHECK ((`balance` >= 0))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Table structure for table `webhook_destinations`
--

/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `webhook_destinations` (
  `id` binary(16) NOT NULL,
  `active` bit(1) NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `secret_encrypted` varchar(512) NOT NULL,
  `updated_at` datetime(6) NOT NULL,
  `url` varchar(2048) NOT NULL,
  `version` bigint NOT NULL,
  `merchant_id` binary(16) NOT NULL,
  PRIMARY KEY (`id`),
  KEY `FKjwtyhrn4745ecs02qmox5wo5p` (`merchant_id`),
  CONSTRAINT `FKjwtyhrn4745ecs02qmox5wo5p` FOREIGN KEY (`merchant_id`) REFERENCES `merchants` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;

-- Dump completed on 2026-12-26 22:09:07
