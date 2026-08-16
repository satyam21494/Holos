-- Stage 4 of the rebuild plan: a tenant may optionally attach a webhook to a post-call analysis
-- schema, so a result is delivered rather than only sitting in post_call_analysis_result waiting to
-- be read. Nullable and separate from schema creation on purpose — most schemas may exist purely for
-- dashboard read, and PostCallAnalysisSchemaService.configureWebhookDelivery is its own, later step,
-- not a required part of registration.

ALTER TABLE post_call_analysis_schema ADD COLUMN webhook_url VARCHAR(1000);
