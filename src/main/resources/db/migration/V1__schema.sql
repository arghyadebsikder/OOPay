CREATE TABLE accounts (id UUID PRIMARY KEY, created_at TIMESTAMP WITH TIME ZONE NOT NULL, user_id UUID UNIQUE, account_no VARCHAR(255) NOT NULL UNIQUE, type VARCHAR(255) NOT NULL, name VARCHAR(255) NOT NULL, balance NUMERIC(14,2) NOT NULL, status VARCHAR(255) NOT NULL, version BIGINT NOT NULL DEFAULT 0, CONSTRAINT customer_nonnegative CHECK (type <> 'CUSTOMER' OR balance >= 0));
CREATE TABLE users (
 id UUID PRIMARY KEY,
 created_at TIMESTAMP WITH TIME ZONE NOT NULL,
 full_name VARCHAR(255),
 mobile VARCHAR(255) UNIQUE,
 email VARCHAR(255),
 password_hash VARCHAR(255),
 pin_hash VARCHAR(255),
 role VARCHAR(255),
 status VARCHAR(255),
 failed_logins INTEGER NOT NULL DEFAULT 0,
 locked_until TIMESTAMP WITH TIME ZONE,
 failed_pins INTEGER NOT NULL DEFAULT 0,
 pin_locked_until TIMESTAMP WITH TIME ZONE,
 last_login_at TIMESTAMP WITH TIME ZONE
);
CREATE TABLE transactions (
 id UUID PRIMARY KEY,
 created_at TIMESTAMP WITH TIME ZONE NOT NULL,
 trx_id VARCHAR(255) UNIQUE,
 type VARCHAR(255),
 status VARCHAR(255),
 amount NUMERIC(14,2),
 fee NUMERIC(14,2),
 from_account_id UUID,
 to_account_id UUID,
 actor_user_id UUID,
 note VARCHAR(2048),
 reference VARCHAR(2048),
 channel VARCHAR(255),
 details JSONB,
 idempotency_key VARCHAR(255) UNIQUE,
 reversal_of UUID UNIQUE,
 CHECK (amount > 0 AND fee >= 0)
);
CREATE TABLE ledger_entries (
 id UUID PRIMARY KEY,
 created_at TIMESTAMP WITH TIME ZONE NOT NULL,
 transaction_id UUID,
 account_id UUID,
 direction VARCHAR(255),
 amount NUMERIC(14,2),
 balance_after NUMERIC(14,2),
 CHECK (amount > 0 AND direction IN ('DEBIT','CREDIT'))
);
CREATE TABLE receipts (
 id UUID PRIMARY KEY,
 created_at TIMESTAMP WITH TIME ZONE NOT NULL,
 receipt_no VARCHAR(255) UNIQUE,
 transaction_id UUID UNIQUE,
 snapshot JSONB
);
CREATE TABLE contacts (
 id UUID PRIMARY KEY,
 created_at TIMESTAMP WITH TIME ZONE NOT NULL,
 user_id UUID,
 name VARCHAR(255),
 mobile VARCHAR(255),
 account_no VARCHAR(255),
 kind VARCHAR(255),
 nickname VARCHAR(255)
);
CREATE TABLE operators (
 id UUID PRIMARY KEY,
 created_at TIMESTAMP WITH TIME ZONE NOT NULL,
 name VARCHAR(255),
 code VARCHAR(255),
 prefixes VARCHAR(255),
 account_id UUID
);
CREATE TABLE recharge_packages (
 id UUID PRIMARY KEY,
 created_at TIMESTAMP WITH TIME ZONE NOT NULL,
 operator_id UUID,
 kind VARCHAR(255),
 label VARCHAR(255),
 price NUMERIC(14,2),
 validity_days INTEGER NOT NULL DEFAULT 0
);
CREATE TABLE billers (
 id UUID PRIMARY KEY,
 created_at TIMESTAMP WITH TIME ZONE NOT NULL,
 name VARCHAR(255),
 category VARCHAR(255),
 input_label VARCHAR(255),
 account_id UUID,
 active BOOLEAN NOT NULL DEFAULT FALSE
);
CREATE TABLE bill_payments (
 id UUID PRIMARY KEY,
 created_at TIMESTAMP WITH TIME ZONE NOT NULL,
 transaction_id UUID,
 biller_id UUID,
 customer_no VARCHAR(255),
 bill_month VARCHAR(255),
 bill_amount NUMERIC(14,2),
 late_fee NUMERIC(14,2)
);
CREATE TABLE institutions (
 id UUID PRIMARY KEY,
 created_at TIMESTAMP WITH TIME ZONE NOT NULL,
 name VARCHAR(255),
 kind VARCHAR(255),
 city VARCHAR(255),
 account_id UUID,
 active BOOLEAN NOT NULL DEFAULT FALSE
);
CREATE TABLE fee_types (
 id UUID PRIMARY KEY,
 created_at TIMESTAMP WITH TIME ZONE NOT NULL,
 institution_id UUID,
 name VARCHAR(255),
 default_amount NUMERIC(14,2)
);
CREATE TABLE education_payments (
 id UUID PRIMARY KEY,
 created_at TIMESTAMP WITH TIME ZONE NOT NULL,
 transaction_id UUID,
 institution_id UUID,
 student_name VARCHAR(255),
 student_id VARCHAR(255),
 class_or_program VARCHAR(255),
 term VARCHAR(255),
 fee_type VARCHAR(255)
);
CREATE TABLE merchants (
 id UUID PRIMARY KEY,
 created_at TIMESTAMP WITH TIME ZONE NOT NULL,
 name VARCHAR(255),
 category VARCHAR(255),
 merchant_code VARCHAR(255) UNIQUE,
 city VARCHAR(255),
 mcc VARCHAR(255),
 account_id UUID,
 qr_payload VARCHAR(2048),
 active BOOLEAN NOT NULL DEFAULT FALSE
);
CREATE TABLE loan_products (
 id UUID PRIMARY KEY,
 created_at TIMESTAMP WITH TIME ZONE NOT NULL,
 name VARCHAR(255),
 min_amount NUMERIC(14,2),
 max_amount NUMERIC(14,2),
 annual_rate NUMERIC(14,2),
 tenures VARCHAR(255),
 processing_fee_percent NUMERIC(14,2),
 active BOOLEAN NOT NULL DEFAULT FALSE
);
CREATE TABLE loans (
 id UUID PRIMARY KEY,
 created_at TIMESTAMP WITH TIME ZONE NOT NULL,
 user_id UUID,
 product_id UUID,
 principal NUMERIC(14,2),
 annual_rate NUMERIC(14,2),
 tenure_months INTEGER NOT NULL DEFAULT 0,
 emi NUMERIC(14,2),
 purpose VARCHAR(2048),
 status VARCHAR(255),
 decided_by UUID,
 decided_at TIMESTAMP WITH TIME ZONE,
 remark VARCHAR(2048),
 disbursed_trx_id UUID,
 outstanding NUMERIC(14,2)
);
CREATE TABLE loan_installments (
 id UUID PRIMARY KEY,
 created_at TIMESTAMP WITH TIME ZONE NOT NULL,
 loan_id UUID,
 installment_no INTEGER NOT NULL DEFAULT 0,
 due_date DATE,
 amount NUMERIC(14,2),
 principal_part NUMERIC(14,2),
 interest_part NUMERIC(14,2),
 late_fee NUMERIC(14,2),
 status VARCHAR(255),
 paid_trx_id UUID
);
CREATE TABLE charge_rules (
 id UUID PRIMARY KEY,
 created_at TIMESTAMP WITH TIME ZONE NOT NULL,
 trx_type VARCHAR(255) UNIQUE,
 fee_kind VARCHAR(255),
 flat_amount NUMERIC(14,2),
 percent NUMERIC(14,2),
 min_fee NUMERIC(14,2),
 max_fee NUMERIC(14,2),
 min_amount NUMERIC(14,2),
 max_amount NUMERIC(14,2),
 daily_limit NUMERIC(14,2),
 monthly_limit NUMERIC(14,2)
);
CREATE TABLE notifications (
 id UUID PRIMARY KEY,
 created_at TIMESTAMP WITH TIME ZONE NOT NULL,
 user_id UUID,
 title VARCHAR(255),
 message VARCHAR(2048),
 is_read BOOLEAN NOT NULL DEFAULT FALSE
);
CREATE TABLE login_history (
 id UUID PRIMARY KEY,
 created_at TIMESTAMP WITH TIME ZONE NOT NULL,
 user_id UUID,
 mobile_tried VARCHAR(255),
 ip VARCHAR(255),
 device VARCHAR(2048),
 success BOOLEAN NOT NULL DEFAULT FALSE
);
CREATE TABLE audit_logs (
 id UUID PRIMARY KEY,
 created_at TIMESTAMP WITH TIME ZONE NOT NULL,
 actor_user_id UUID,
 actor_role VARCHAR(255),
 category VARCHAR(255),
 action VARCHAR(255),
 entity_type VARCHAR(255),
 entity_id VARCHAR(255),
 result VARCHAR(255),
 ip VARCHAR(255),
 user_agent VARCHAR(2048),
 details JSONB
);
CREATE TABLE app_settings (
 id UUID PRIMARY KEY,
 created_at TIMESTAMP WITH TIME ZONE NOT NULL,
 setting_key VARCHAR(255) UNIQUE,
 setting_value VARCHAR(2048)
);
ALTER TABLE accounts ADD CONSTRAINT fk_accounts_user_id FOREIGN KEY (user_id) REFERENCES users(id);
ALTER TABLE transactions ADD CONSTRAINT fk_transactions_from_account_id FOREIGN KEY (from_account_id) REFERENCES accounts(id);
ALTER TABLE transactions ADD CONSTRAINT fk_transactions_to_account_id FOREIGN KEY (to_account_id) REFERENCES accounts(id);
ALTER TABLE transactions ADD CONSTRAINT fk_transactions_actor_user_id FOREIGN KEY (actor_user_id) REFERENCES users(id);
ALTER TABLE transactions ADD CONSTRAINT fk_transactions_reversal_of FOREIGN KEY (reversal_of) REFERENCES transactions(id);
ALTER TABLE ledger_entries ADD CONSTRAINT fk_ledger_entries_transaction_id FOREIGN KEY (transaction_id) REFERENCES transactions(id);
ALTER TABLE ledger_entries ADD CONSTRAINT fk_ledger_entries_account_id FOREIGN KEY (account_id) REFERENCES accounts(id);
ALTER TABLE receipts ADD CONSTRAINT fk_receipts_transaction_id FOREIGN KEY (transaction_id) REFERENCES transactions(id);
ALTER TABLE contacts ADD CONSTRAINT fk_contacts_user_id FOREIGN KEY (user_id) REFERENCES users(id);
ALTER TABLE operators ADD CONSTRAINT fk_operators_account_id FOREIGN KEY (account_id) REFERENCES accounts(id);
ALTER TABLE recharge_packages ADD CONSTRAINT fk_recharge_packages_operator_id FOREIGN KEY (operator_id) REFERENCES operators(id);
ALTER TABLE billers ADD CONSTRAINT fk_billers_account_id FOREIGN KEY (account_id) REFERENCES accounts(id);
ALTER TABLE bill_payments ADD CONSTRAINT fk_bill_payments_transaction_id FOREIGN KEY (transaction_id) REFERENCES transactions(id);
ALTER TABLE bill_payments ADD CONSTRAINT fk_bill_payments_biller_id FOREIGN KEY (biller_id) REFERENCES billers(id);
ALTER TABLE institutions ADD CONSTRAINT fk_institutions_account_id FOREIGN KEY (account_id) REFERENCES accounts(id);
ALTER TABLE fee_types ADD CONSTRAINT fk_fee_types_institution_id FOREIGN KEY (institution_id) REFERENCES institutions(id);
ALTER TABLE education_payments ADD CONSTRAINT fk_education_payments_transaction_id FOREIGN KEY (transaction_id) REFERENCES transactions(id);
ALTER TABLE education_payments ADD CONSTRAINT fk_education_payments_institution_id FOREIGN KEY (institution_id) REFERENCES institutions(id);
ALTER TABLE merchants ADD CONSTRAINT fk_merchants_account_id FOREIGN KEY (account_id) REFERENCES accounts(id);
ALTER TABLE loans ADD CONSTRAINT fk_loans_user_id FOREIGN KEY (user_id) REFERENCES users(id);
ALTER TABLE loans ADD CONSTRAINT fk_loans_product_id FOREIGN KEY (product_id) REFERENCES loan_products(id);
ALTER TABLE loans ADD CONSTRAINT fk_loans_decided_by FOREIGN KEY (decided_by) REFERENCES users(id);
ALTER TABLE loans ADD CONSTRAINT fk_loans_disbursed_trx_id FOREIGN KEY (disbursed_trx_id) REFERENCES transactions(id);
ALTER TABLE loan_installments ADD CONSTRAINT fk_loan_installments_loan_id FOREIGN KEY (loan_id) REFERENCES loans(id);
ALTER TABLE loan_installments ADD CONSTRAINT fk_loan_installments_paid_trx_id FOREIGN KEY (paid_trx_id) REFERENCES transactions(id);
ALTER TABLE notifications ADD CONSTRAINT fk_notifications_user_id FOREIGN KEY (user_id) REFERENCES users(id);
ALTER TABLE login_history ADD CONSTRAINT fk_login_history_user_id FOREIGN KEY (user_id) REFERENCES users(id);
ALTER TABLE audit_logs ADD CONSTRAINT fk_audit_logs_actor_user_id FOREIGN KEY (actor_user_id) REFERENCES users(id);
CREATE INDEX idx_trx_from ON transactions(from_account_id,created_at DESC);
CREATE INDEX idx_trx_to ON transactions(to_account_id,created_at DESC);
CREATE INDEX idx_audit_date ON audit_logs(created_at DESC);
CREATE INDEX idx_audit_actor ON audit_logs(actor_user_id);
CREATE INDEX idx_ledger_account ON ledger_entries(account_id,created_at);