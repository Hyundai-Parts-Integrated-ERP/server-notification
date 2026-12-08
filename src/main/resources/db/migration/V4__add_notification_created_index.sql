CREATE INDEX idx_notifications_created
    ON notifications (created_at DESC, id DESC);
