CREATE INDEX idx_notifications_recipient_created
    ON notifications (recipient_employee_number, created_at DESC, id DESC);

CREATE INDEX idx_notifications_recipient_unread
    ON notifications (recipient_employee_number)
    WHERE read_at IS NULL;