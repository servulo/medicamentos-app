ALTER TABLE treatment_schedules
    ADD COLUMN last_activated_at TIMESTAMP WITH TIME ZONE;

UPDATE treatment_schedules SET last_activated_at = created_at;

ALTER TABLE treatment_schedules
    ALTER COLUMN last_activated_at SET NOT NULL;
