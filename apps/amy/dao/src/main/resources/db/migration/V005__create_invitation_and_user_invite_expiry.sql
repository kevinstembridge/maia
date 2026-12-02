ALTER TABLE amy.user ADD COLUMN invite_expires_timestamp timestamp(3) with time zone NULL;
ALTER TABLE amy.user_history ADD COLUMN invite_expires_timestamp timestamp(3) with time zone NULL;


CREATE TABLE amy.invitation (
    created_timestamp timestamp(3) with time zone NOT NULL,
    expires_timestamp timestamp(3) with time zone NOT NULL,
    id uuid NOT NULL,
    purpose text NOT NULL,
    token_hash text NOT NULL,
    used_timestamp timestamp(3) with time zone NULL,
    user_id uuid NOT NULL REFERENCES amy.user(id),
    PRIMARY KEY(id)
);
CREATE UNIQUE INDEX invitation_token_hash_uidx ON amy.invitation(token_hash);
