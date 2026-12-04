ALTER TABLE notifications
    ADD COLUMN source_no TEXT,
    ALTER COLUMN source_id DROP NOT NULL,
    ADD CONSTRAINT chk_notifications_source
        CHECK (source_no IS NOT NULL OR source_id IS NOT NULL);

CREATE TABLE notification_channels (
    notification_id BIGINT NOT NULL REFERENCES notifications(id) ON DELETE CASCADE,
    channel VARCHAR(255) NOT NULL,
    PRIMARY KEY (notification_id, channel)
);

INSERT INTO notification_channels (notification_id, channel)
SELECT id, channel
FROM notifications;

ALTER TABLE notifications DROP COLUMN channel;