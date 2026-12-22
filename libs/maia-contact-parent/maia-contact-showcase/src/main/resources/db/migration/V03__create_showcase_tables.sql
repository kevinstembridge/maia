CREATE TABLE showcase.venue_contact (
    application_id uuid NOT NULL REFERENCES contact.contact_mechanism_application(id),
    created_timestamp timestamp(3) with time zone NOT NULL,
    id uuid NOT NULL,
    venue_name text NOT NULL,
    PRIMARY KEY(id)
);
CREATE UNIQUE INDEX venue_contact_application_id_uidx ON showcase.venue_contact(application_id);
