-- TB2. Additive; never backfill notifications from historical business rows.
CREATE TABLE IF NOT EXISTS management_event_outbox (
 id varchar(36) NOT NULL PRIMARY KEY, source_key varchar(180) NOT NULL,
 kind varchar(40) NOT NULL, resource_id varchar(80) NOT NULL, branch_id bigint NOT NULL,
 title varchar(160) NOT NULL, occurred_at datetime(6) NOT NULL,
 status varchar(12) NOT NULL, delivered_at datetime(6) NULL,
 UNIQUE KEY uk_management_event_source(source_key),
 INDEX ix_management_outbox(status,occurred_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE IF NOT EXISTS management_notifications (
 id varchar(36) NOT NULL PRIMARY KEY, event_id varchar(36) NOT NULL,
 account_id bigint NOT NULL, branch_id bigint NOT NULL,
 kind varchar(40) NOT NULL, resource_id varchar(80) NOT NULL, title varchar(160) NOT NULL,
 created_at datetime(6) NOT NULL, read_at datetime(6) NULL,
 UNIQUE KEY uk_management_recipient(event_id,account_id),
 INDEX ix_management_inbox(account_id,branch_id,created_at,id),
 INDEX ix_management_unread(account_id,read_at,branch_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
