CREATE UNIQUE INDEX subtype_link_city_country_region_name_key ON maia.subtype_link_place(country_id, region_id, lower(name), type_discriminator) NULLS NOT DISTINCT WHERE type_discriminator = 'CITY';
