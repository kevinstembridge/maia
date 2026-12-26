CREATE UNIQUE INDEX subtype_link_region_country_name_key ON maia.subtype_link_place(country_id, lower(name), type_discriminator) WHERE type_discriminator = 'REGION';
CREATE UNIQUE INDEX subtype_link_country_name_key ON maia.subtype_link_place(name, type_discriminator) WHERE type_discriminator = 'COUNTRY';
