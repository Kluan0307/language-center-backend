-- TB4-TB5. Preserve all existing event/read rows. NULL branch is a system ticket.
ALTER TABLE management_event_outbox MODIFY branch_id bigint NULL;
ALTER TABLE management_notifications MODIFY branch_id bigint NULL;
CREATE TABLE IF NOT EXISTS management_notification_rollout (
 code varchar(40) NOT NULL PRIMARY KEY, enabled_at datetime(6) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
INSERT INTO management_notification_rollout(code,enabled_at)
SELECT 'due-events',NOW(6) WHERE NOT EXISTS(SELECT 1 FROM management_notification_rollout WHERE code='due-events');
