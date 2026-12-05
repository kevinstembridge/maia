-- Precanned user group and users for development. (Amy has no startup seeder: this is the only source of its first admin.) Both sign in with the password: amy_password
-- Change or remove these before any real deployment.
-- Passwords are stored as '{bcrypt}' + a bcrypt hash, which the DelegatingPasswordEncoder verifies.

insert into amy.user (
    authorities,
    created_timestamp,
    email_address,
    encrypted_password,
    id,
    name,
    state,
    version
) values (
    '{AMY_SYSADMIN}',
    current_timestamp,
    'sysadmin@amy.local',
    '{bcrypt}$2a$10$IF2RXxIrq.p6YosknvkCteAFLlZ07iKyS4.uXH6bnAWWXOsB6TRqO',
    gen_random_uuid(),
    'System Administrator',
    'ACTIVE',
    1
);


insert into amy.user (
    authorities,
    created_timestamp,
    email_address,
    encrypted_password,
    id,
    name,
    state,
    version
) values (
    '{}',
    current_timestamp,
    'user@amy.local',
    '{bcrypt}$2a$10$o0Kjv9q5BVbLuDW7KBcsWeBGR4feIuZlWOSH6ciPc3ZrMN68VBFGy',
    gen_random_uuid(),
    'Plain User',
    'ACTIVE',
    1
);


insert into amy.user_group (
    authorities,
    created_timestamp,
    description,
    id,
    name,
    version
) values (
    '{AMY_SYSADMIN, MAIA_PROPS_READ, MAIA_PROPS_WRITE, MAIA_TOGGLES_READ, MAIA_TOGGLES_WRITE}',
    current_timestamp,
    'Global administration and Maia''s operations dashboards. Never link this group to a project.',
    gen_random_uuid(),
    'System administrators',
    1
);


insert into amy.user_group_membership (
    created_timestamp,
    id,
    user_id,
    user_group_id,
    version
) values (
    current_timestamp,
    gen_random_uuid(),
    (select id from amy.user where email_address = 'sysadmin@amy.local'),
    (select id from amy.user_group where name = 'System administrators'),
    1
);


-- History rows for the records above, as the application would have written them, so that history records referring
-- to these users and group (a project's created-by, a membership) satisfy their foreign keys.
insert into amy.user_history (authorities, change_type, created_timestamp, email_address, encrypted_password, id, name, state, version)
select authorities, 'CREATE', created_timestamp, email_address, encrypted_password, id, name, state, version
from amy.user;


insert into amy.user_group_history (authorities, change_type, created_timestamp, description, id, name, version)
select authorities, 'CREATE', created_timestamp, description, id, name, version
from amy.user_group;


insert into amy.user_group_membership_history (change_type, created_timestamp, id, user_id, user_group_id, user_group_version, user_version, version)
select 'CREATE', m.created_timestamp, m.id, m.user_id, m.user_group_id, g.version, u.version, m.version
from amy.user_group_membership m
join amy.user u on u.id = m.user_id
join amy.user_group g on g.id = m.user_group_id;
