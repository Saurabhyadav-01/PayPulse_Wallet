INSERT INTO ledger_accounts (id,account_code,account_type,active,created_at,currency,name)
SELECT UUID_TO_BIN(UUID()),'BANK_CLEARING','ASSET',1,UTC_TIMESTAMP(6),'INR','Bank clearing'
WHERE NOT EXISTS (SELECT 1 FROM ledger_accounts WHERE account_code='BANK_CLEARING');

INSERT INTO ledger_accounts (id,account_code,account_type,active,created_at,currency,name)
SELECT UUID_TO_BIN(UUID()),'PLATFORM_REVENUE','REVENUE',1,UTC_TIMESTAMP(6),'INR','Platform revenue'
WHERE NOT EXISTS (SELECT 1 FROM ledger_accounts WHERE account_code='PLATFORM_REVENUE');
