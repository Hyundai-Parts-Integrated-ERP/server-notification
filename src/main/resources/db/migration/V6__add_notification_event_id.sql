CREATE TABLE notification_publications
(
    event_id VARCHAR(128) PRIMARY KEY
);

ALTER TABLE notifications
    ADD COLUMN event_id VARCHAR(128)
        REFERENCES notification_publications (event_id),
    ADD CONSTRAINT uq_notifications_event_recipient
        UNIQUE (event_id, recipient_employee_number);
