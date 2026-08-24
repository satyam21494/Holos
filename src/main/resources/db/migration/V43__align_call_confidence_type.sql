-- CallSessionRecord stores confidence as a Java double. Keep the persisted type aligned
-- with the entity so Hibernate validation works for both local H2 and PostgreSQL.
ALTER TABLE call_sessions
    ALTER COLUMN confidence SET DATA TYPE DOUBLE PRECISION;

ALTER TABLE operator_alert_rule
    ALTER COLUMN threshold SET DATA TYPE DOUBLE PRECISION;

ALTER TABLE operator_alert_event
    ALTER COLUMN observed_value SET DATA TYPE DOUBLE PRECISION;

ALTER TABLE operator_alert_event
    ALTER COLUMN threshold SET DATA TYPE DOUBLE PRECISION;
