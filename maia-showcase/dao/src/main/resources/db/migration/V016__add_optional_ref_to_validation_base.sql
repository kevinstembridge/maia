ALTER TABLE maia.validation_base ADD COLUMN optional_ref_id uuid NULL REFERENCES maia.validation_ref(id);
