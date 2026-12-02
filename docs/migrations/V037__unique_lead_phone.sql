-- Run in a maintenance window with lead writes stopped. The first ALTER fails
-- if any existing phone numbers are equivalent after normalization.
ALTER TABLE leads ADD COLUMN normalized_phone VARCHAR(255)
  GENERATED ALWAYS AS (
    CASE
      WHEN LEFT(REGEXP_REPLACE(phone, '[[:space:].()-]', ''), 3) = '+84'
        THEN CONCAT('0', SUBSTRING(REGEXP_REPLACE(phone, '[[:space:].()-]', ''), 4))
      WHEN LEFT(REGEXP_REPLACE(phone, '[[:space:].()-]', ''), 2) = '84'
        THEN CONCAT('0', SUBSTRING(REGEXP_REPLACE(phone, '[[:space:].()-]', ''), 3))
      ELSE REGEXP_REPLACE(phone, '[[:space:].()-]', '')
    END
  ) STORED,
  ADD UNIQUE INDEX uk_leads_normalized_phone (normalized_phone);

UPDATE leads SET phone = normalized_phone WHERE BINARY phone <> BINARY normalized_phone;

ALTER TABLE leads
  ADD UNIQUE INDEX uk_leads_phone (phone),
  DROP INDEX uk_leads_normalized_phone,
  DROP COLUMN normalized_phone;
