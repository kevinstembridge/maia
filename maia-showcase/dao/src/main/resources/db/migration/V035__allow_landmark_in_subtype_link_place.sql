-- SubtypeLinkLandmark -> LANDMARK. Its country and region are both optional, so the presence constraints stay as they are.
ALTER TABLE maia.subtype_link_place
    DROP CONSTRAINT subtype_link_place_type_discriminator_chk,
    ADD CONSTRAINT subtype_link_place_type_discriminator_chk CHECK (type_discriminator IN ('CITY', 'COUNTRY', 'LANDMARK', 'REGION'));
