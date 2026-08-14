-- F3: the financial workflow tables carried no tenant partition key. Backfill existing rows to the
-- demo tenant that produced them, then require the column going forward.

ALTER TABLE card_block_cases ADD COLUMN tenant_id VARCHAR(80);
ALTER TABLE balance_inquiry_cases ADD COLUMN tenant_id VARCHAR(80);
ALTER TABLE loan_emi_inquiry_cases ADD COLUMN tenant_id VARCHAR(80);
ALTER TABLE bill_payment_cases ADD COLUMN tenant_id VARCHAR(80);

UPDATE card_block_cases SET tenant_id = 'platform-demo' WHERE tenant_id IS NULL;
UPDATE balance_inquiry_cases SET tenant_id = 'platform-demo' WHERE tenant_id IS NULL;
UPDATE loan_emi_inquiry_cases SET tenant_id = 'platform-demo' WHERE tenant_id IS NULL;
UPDATE bill_payment_cases SET tenant_id = 'platform-demo' WHERE tenant_id IS NULL;

ALTER TABLE card_block_cases ALTER COLUMN tenant_id SET NOT NULL;
ALTER TABLE balance_inquiry_cases ALTER COLUMN tenant_id SET NOT NULL;
ALTER TABLE loan_emi_inquiry_cases ALTER COLUMN tenant_id SET NOT NULL;
ALTER TABLE bill_payment_cases ALTER COLUMN tenant_id SET NOT NULL;

CREATE INDEX idx_card_block_cases_tenant ON card_block_cases(tenant_id, created_at DESC);
CREATE INDEX idx_balance_inquiry_cases_tenant ON balance_inquiry_cases(tenant_id, created_at DESC);
CREATE INDEX idx_loan_emi_inquiry_cases_tenant ON loan_emi_inquiry_cases(tenant_id, created_at DESC);
CREATE INDEX idx_bill_payment_cases_tenant ON bill_payment_cases(tenant_id, created_at DESC);

-- F4: the dashboard reads the audit outbox with no tenant predicate.
ALTER TABLE outbox_events ADD COLUMN tenant_id VARCHAR(80);
CREATE INDEX idx_outbox_events_tenant ON outbox_events(tenant_id, created_at DESC);
