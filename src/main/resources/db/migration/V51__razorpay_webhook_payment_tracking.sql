-- Tracks a real confirmed payment against an invoice, set only by RazorpayWebhookService once
-- Razorpay's own webhook confirms an invoice.paid/payment.captured event. Before this, the
-- billing_invoice.status column could only ever reach ISSUED or FAILED -- there was no way for
-- this codebase to represent "the customer actually paid," since nothing consumed Razorpay's
-- payment confirmation.
ALTER TABLE billing_invoice ADD COLUMN razorpay_payment_id VARCHAR(80);
ALTER TABLE billing_invoice ADD COLUMN paid_at TIMESTAMP(6) WITH TIME ZONE;

CREATE INDEX idx_billing_invoice_razorpay_invoice_id ON billing_invoice (razorpay_invoice_id);
