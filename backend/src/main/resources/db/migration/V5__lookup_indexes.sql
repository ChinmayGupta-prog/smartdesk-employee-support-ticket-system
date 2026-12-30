-- PostgreSQL does not index foreign keys by itself, so these lookups read the whole table without an index.
CREATE INDEX idx_tickets_employee ON tickets (employee_id, created_at DESC);
CREATE INDEX idx_tickets_assigned_agent ON tickets (assigned_agent_id, created_at DESC);
CREATE INDEX idx_tickets_status ON tickets (status, created_at DESC);
CREATE INDEX idx_tickets_created_at ON tickets (created_at DESC);
CREATE INDEX idx_comments_ticket ON comments (ticket_id, created_at);
CREATE INDEX idx_attachments_ticket ON attachments (ticket_id);
CREATE INDEX idx_status_history_ticket ON status_history (ticket_id, changed_at);
CREATE INDEX idx_notifications_user ON notifications (user_id, created_at DESC);
CREATE INDEX idx_refresh_tokens_user ON refresh_tokens (user_id);
