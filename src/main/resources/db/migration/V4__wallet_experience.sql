ALTER TABLE users ADD COLUMN google_subject VARCHAR(255) UNIQUE;
UPDATE users SET role='CUSTOMER', full_name='Samira Ahmed' WHERE role='AUDITOR';
INSERT INTO accounts (id,created_at,user_id,account_no,type,name,balance,status,version)
SELECT '64000000-0000-4000-8000-000000000001',CURRENT_TIMESTAMP,id,'100000000040','CUSTOMER',full_name,0,'ACTIVE',0 FROM users WHERE mobile='01700000006';
INSERT INTO users (id,created_at,full_name,mobile,email,password_hash,pin_hash,role,status)
SELECT '64000000-0000-4000-8000-000000000002',CURRENT_TIMESTAMP,'North End Coffee','01700000007','merchant@oopay.demo',password_hash,pin_hash,'MERCHANT','ACTIVE' FROM users WHERE mobile='01700000001';
UPDATE accounts SET user_id='64000000-0000-4000-8000-000000000002' WHERE account_no='100000000013';
INSERT INTO accounts (id,created_at,user_id,account_no,type,name,balance,status,version)
SELECT '64000000-0000-4000-8000-000000000003',CURRENT_TIMESTAMP,id,'100000000041','ADMIN',full_name,0,'ACTIVE',0 FROM users WHERE mobile='01700000005';
INSERT INTO accounts (id,created_at,user_id,account_no,type,name,balance,status,version) VALUES ('64000000-0000-4000-8000-000000000004',CURRENT_TIMESTAMP,NULL,'100000000042','INSTITUTION','Daffodil International University',0,'ACTIVE',0);
INSERT INTO institutions (id,created_at,name,kind,city,account_id,active) VALUES ('64000000-0000-4000-8000-000000000005',CURRENT_TIMESTAMP,'Daffodil International University','UNIVERSITY','Dhaka','64000000-0000-4000-8000-000000000004',TRUE);
INSERT INTO fee_types (id,created_at,institution_id,name,default_amount) VALUES ('64000000-0000-4000-8000-000000000006',CURRENT_TIMESTAMP,'64000000-0000-4000-8000-000000000005','Tuition',3000);
INSERT INTO fee_types (id,created_at,institution_id,name,default_amount) VALUES ('64000000-0000-4000-8000-000000000007',CURRENT_TIMESTAMP,'64000000-0000-4000-8000-000000000005','Admission',5000);
INSERT INTO fee_types (id,created_at,institution_id,name,default_amount) VALUES ('64000000-0000-4000-8000-000000000008',CURRENT_TIMESTAMP,'64000000-0000-4000-8000-000000000005','Exam',1500);
