-- Enforce the Subtype presence rules of every Entity hierarchy and its history table.

ALTER TABLE maia.party
    ADD CONSTRAINT party_type_discriminator_chk CHECK (type_discriminator IN ('ORG', 'PER', 'USR')),
    ADD CONSTRAINT party_authorities_chk CHECK ((type_discriminator NOT IN ('USR') OR authorities IS NOT NULL) AND (type_discriminator NOT IN ('ORG', 'PER') OR authorities IS NULL)),
    ADD CONSTRAINT party_encrypted_password_chk CHECK ((type_discriminator NOT IN ('USR') OR encrypted_password IS NOT NULL) AND (type_discriminator NOT IN ('ORG', 'PER') OR encrypted_password IS NULL)),
    ADD CONSTRAINT party_first_name_chk CHECK (type_discriminator NOT IN ('ORG') OR first_name IS NULL),
    ADD CONSTRAINT party_last_name_chk CHECK ((type_discriminator NOT IN ('PER', 'USR') OR last_name IS NOT NULL) AND (type_discriminator NOT IN ('ORG') OR last_name IS NULL)),
    ADD CONSTRAINT party_org_name_chk CHECK ((type_discriminator NOT IN ('ORG') OR org_name IS NOT NULL) AND (type_discriminator NOT IN ('PER', 'USR') OR org_name IS NULL));

ALTER TABLE maia.party_history
    ADD CONSTRAINT party_history_type_discriminator_chk CHECK (type_discriminator IN ('ORG', 'PER', 'USR')),
    ADD CONSTRAINT party_history_authorities_chk CHECK ((type_discriminator NOT IN ('USR') OR authorities IS NOT NULL) AND (type_discriminator NOT IN ('ORG', 'PER') OR authorities IS NULL)),
    ADD CONSTRAINT party_history_encrypted_password_chk CHECK ((type_discriminator NOT IN ('USR') OR encrypted_password IS NOT NULL) AND (type_discriminator NOT IN ('ORG', 'PER') OR encrypted_password IS NULL)),
    ADD CONSTRAINT party_history_first_name_chk CHECK (type_discriminator NOT IN ('ORG') OR first_name IS NULL),
    ADD CONSTRAINT party_history_last_name_chk CHECK ((type_discriminator NOT IN ('PER', 'USR') OR last_name IS NOT NULL) AND (type_discriminator NOT IN ('ORG') OR last_name IS NULL)),
    ADD CONSTRAINT party_history_org_name_chk CHECK ((type_discriminator NOT IN ('ORG') OR org_name IS NOT NULL) AND (type_discriminator NOT IN ('PER', 'USR') OR org_name IS NULL));

ALTER TABLE maia.user_group
    ADD CONSTRAINT user_group_type_discriminator_chk CHECK (type_discriminator IN ('OUG', 'UG')),
    ADD CONSTRAINT user_group_org_id_chk CHECK ((type_discriminator NOT IN ('OUG') OR org_id IS NOT NULL) AND (type_discriminator NOT IN ('UG') OR org_id IS NULL));

ALTER TABLE maia.user_group_history
    ADD CONSTRAINT user_group_history_type_discriminator_chk CHECK (type_discriminator IN ('OUG', 'UG')),
    ADD CONSTRAINT user_group_history_org_id_chk CHECK ((type_discriminator NOT IN ('OUG') OR org_id IS NOT NULL) AND (type_discriminator NOT IN ('UG') OR org_id IS NULL)),
    ADD CONSTRAINT user_group_history_org_version_chk CHECK ((type_discriminator NOT IN ('OUG') OR org_version IS NOT NULL) AND (type_discriminator NOT IN ('UG') OR org_version IS NULL));

ALTER TABLE maia.grandparent
    ADD CONSTRAINT grandparent_type_discriminator_chk CHECK (type_discriminator IN ('CHILD1', 'SUB1', 'SUB2')),
    ADD CONSTRAINT grandparent_some_int_chk CHECK ((type_discriminator NOT IN ('CHILD1', 'SUB2') OR some_int IS NOT NULL) AND (type_discriminator NOT IN ('SUB1') OR some_int IS NULL)),
    ADD CONSTRAINT grandparent_some_string_chk CHECK ((type_discriminator NOT IN ('CHILD1', 'SUB1') OR some_string IS NOT NULL) AND (type_discriminator NOT IN ('SUB2') OR some_string IS NULL)),
    ADD CONSTRAINT grandparent_some_unique_string_chk CHECK (type_discriminator NOT IN ('CHILD1', 'SUB1', 'SUB2') OR some_unique_string IS NOT NULL);

ALTER TABLE maia.history_super
    ADD CONSTRAINT history_super_type_discriminator_chk CHECK (type_discriminator IN ('SUB1', 'SUB2')),
    ADD CONSTRAINT history_super_some_int_chk CHECK ((type_discriminator NOT IN ('SUB2') OR some_int IS NOT NULL) AND (type_discriminator NOT IN ('SUB1') OR some_int IS NULL)),
    ADD CONSTRAINT history_super_some_string_chk CHECK ((type_discriminator NOT IN ('SUB1') OR some_string IS NOT NULL) AND (type_discriminator NOT IN ('SUB2') OR some_string IS NULL));

ALTER TABLE maia.history_super_history
    ADD CONSTRAINT history_super_history_type_discriminator_chk CHECK (type_discriminator IN ('SUB1', 'SUB2')),
    ADD CONSTRAINT history_super_history_some_int_chk CHECK ((type_discriminator NOT IN ('SUB2') OR some_int IS NOT NULL) AND (type_discriminator NOT IN ('SUB1') OR some_int IS NULL)),
    ADD CONSTRAINT history_super_history_some_string_chk CHECK ((type_discriminator NOT IN ('SUB1') OR some_string IS NOT NULL) AND (type_discriminator NOT IN ('SUB2') OR some_string IS NULL));

ALTER TABLE maia.validation_base
    ADD CONSTRAINT validation_base_type_discriminator_chk CHECK (type_discriminator IN ('SAMPLE')),
    ADD CONSTRAINT validation_base_email_chk CHECK (type_discriminator NOT IN ('SAMPLE') OR email IS NOT NULL),
    ADD CONSTRAINT validation_base_group_code_chk CHECK (type_discriminator NOT IN ('SAMPLE') OR group_code IS NOT NULL),
    ADD CONSTRAINT validation_base_item_code_chk CHECK (type_discriminator NOT IN ('SAMPLE') OR item_code IS NOT NULL),
    ADD CONSTRAINT validation_base_length_text_chk CHECK (type_discriminator NOT IN ('SAMPLE') OR length_text IS NOT NULL),
    ADD CONSTRAINT validation_base_max_count_chk CHECK (type_discriminator NOT IN ('SAMPLE') OR max_count IS NOT NULL),
    ADD CONSTRAINT validation_base_min_count_chk CHECK (type_discriminator NOT IN ('SAMPLE') OR min_count IS NOT NULL),
    ADD CONSTRAINT validation_base_not_blank_text_chk CHECK (type_discriminator NOT IN ('SAMPLE') OR not_blank_text IS NOT NULL),
    ADD CONSTRAINT validation_base_not_empty_text_chk CHECK (type_discriminator NOT IN ('SAMPLE') OR not_empty_text IS NOT NULL),
    ADD CONSTRAINT validation_base_ref_id_chk CHECK (type_discriminator NOT IN ('SAMPLE') OR ref_id IS NOT NULL),
    ADD CONSTRAINT validation_base_sample_enum_chk CHECK (type_discriminator NOT IN ('SAMPLE') OR sample_enum IS NOT NULL),
    ADD CONSTRAINT validation_base_sample_period_chk CHECK (type_discriminator NOT IN ('SAMPLE') OR sample_period IS NOT NULL),
    ADD CONSTRAINT validation_base_unique_code_chk CHECK (type_discriminator NOT IN ('SAMPLE') OR unique_code IS NOT NULL),
    ADD CONSTRAINT validation_base_website_chk CHECK (type_discriminator NOT IN ('SAMPLE') OR website IS NOT NULL);

ALTER TABLE maia.upsert_modifiable_base
    ADD CONSTRAINT upsert_modifiable_base_type_discriminator_chk CHECK (type_discriminator IN ('LEAF', 'SUB')),
    ADD CONSTRAINT upsert_modifiable_base_extra_chk CHECK ((type_discriminator NOT IN ('LEAF') OR extra IS NOT NULL) AND (type_discriminator NOT IN ('SUB') OR extra IS NULL)),
    ADD CONSTRAINT upsert_modifiable_base_note_chk CHECK (type_discriminator NOT IN ('LEAF', 'SUB') OR note IS NOT NULL);

ALTER TABLE maia.upsert_fixed_base
    ADD CONSTRAINT upsert_fixed_base_type_discriminator_chk CHECK (type_discriminator IN ('LEAF', 'SUB')),
    ADD CONSTRAINT upsert_fixed_base_extra_chk CHECK ((type_discriminator NOT IN ('LEAF') OR extra IS NOT NULL) AND (type_discriminator NOT IN ('SUB') OR extra IS NULL)),
    ADD CONSTRAINT upsert_fixed_base_note_chk CHECK (type_discriminator NOT IN ('LEAF', 'SUB') OR note IS NOT NULL);

ALTER TABLE maia.natural_key_modifiable_base
    ADD CONSTRAINT natural_key_modifiable_base_type_discriminator_chk CHECK (type_discriminator IN ('ONE', 'TWO'));

ALTER TABLE maia.natural_key_fixed_base
    ADD CONSTRAINT natural_key_fixed_base_type_discriminator_chk CHECK (type_discriminator IN ('ONE', 'TWO'));

ALTER TABLE maia.lowercased_index_base
    ADD CONSTRAINT lowercased_index_base_type_discriminator_chk CHECK (type_discriminator IN ('SUB'));

ALTER TABLE maia.subtype_link_place
    ADD CONSTRAINT subtype_link_place_type_discriminator_chk CHECK (type_discriminator IN ('CITY', 'COUNTRY', 'REGION')),
    ADD CONSTRAINT subtype_link_place_country_id_chk CHECK ((type_discriminator NOT IN ('CITY', 'REGION') OR country_id IS NOT NULL) AND (type_discriminator NOT IN ('COUNTRY') OR country_id IS NULL)),
    ADD CONSTRAINT subtype_link_place_region_id_chk CHECK (type_discriminator NOT IN ('COUNTRY', 'REGION') OR region_id IS NULL);

ALTER TABLE maia.nulls_equal_fixed_base
    ADD CONSTRAINT nulls_equal_fixed_base_type_discriminator_chk CHECK (type_discriminator IN ('ONE', 'TWO'));

ALTER TABLE maia.abstract_subtype_root
    ADD CONSTRAINT abstract_subtype_root_type_discriminator_chk CHECK (type_discriminator IN ('LEAF_ONE', 'LEAF_TWO', 'SIBLING'));
