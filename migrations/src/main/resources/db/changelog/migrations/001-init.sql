--liquibase formatted sql

--changeset rajtigo:init
CREATE SCHEMA IF NOT EXISTS rajtigo;

CREATE TABLE IF NOT EXISTS rajtigo.resource_types (
    namespace    VARCHAR(1024) NOT NULL,
    name         VARCHAR(1024) NOT NULL,
    description  TEXT          NOT NULL,
    reference_id SERIAL        NOT NULL,
    CONSTRAINT resource_types_pkey PRIMARY KEY (namespace, name),
    CONSTRAINT resource_types_reference_id_key UNIQUE (reference_id)
);

CREATE TABLE IF NOT EXISTS rajtigo.permissions (
    namespace    VARCHAR(1024) NOT NULL,
    name         VARCHAR(1024) NOT NULL,
    description  TEXT          NOT NULL,
    reference_id SERIAL        NOT NULL,
    CONSTRAINT permissions_pkey PRIMARY KEY (name, namespace),
    CONSTRAINT permissions_reference_id_key UNIQUE (reference_id)
);

CREATE TABLE IF NOT EXISTS rajtigo.permission_resource_types (
    permission    INTEGER NOT NULL,
    resource_type INTEGER NOT NULL,
    CONSTRAINT permission_resource_types_pkey
        PRIMARY KEY (permission, resource_type),
    CONSTRAINT permission_resource_types_permission_fkey
        FOREIGN KEY (permission)
        REFERENCES rajtigo.permissions (reference_id)
        ON DELETE CASCADE,
    CONSTRAINT permission_resource_types_resource_type_fkey
        FOREIGN KEY (resource_type)
        REFERENCES rajtigo.resource_types (reference_id)
        ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS rajtigo.roles (
    namespace    VARCHAR(1024) NOT NULL,
    name         VARCHAR(1024) NOT NULL,
    description  TEXT          NOT NULL,
    reference_id SERIAL        NOT NULL,
    CONSTRAINT roles_pkey PRIMARY KEY (namespace, name),
    CONSTRAINT roles_reference_id_key UNIQUE (reference_id)
);

CREATE TABLE IF NOT EXISTS rajtigo.role_permissions (
    role       INTEGER NOT NULL,
    permission INTEGER NOT NULL,
    CONSTRAINT role_permissions_pkey PRIMARY KEY (role, permission),
    CONSTRAINT role_permissions_role_fkey
        FOREIGN KEY (role)
        REFERENCES rajtigo.roles (reference_id)
        ON DELETE CASCADE,
    CONSTRAINT role_permissions_permission_fkey
        FOREIGN KEY (permission)
        REFERENCES rajtigo.permissions (reference_id)
        ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS rajtigo.role_resource_types (
    role          INTEGER NOT NULL,
    resource_type INTEGER NOT NULL,
    CONSTRAINT role_resource_types_pkey PRIMARY KEY (role, resource_type),
    CONSTRAINT role_resource_types_role_fkey
        FOREIGN KEY (role)
        REFERENCES rajtigo.roles (reference_id)
        ON DELETE CASCADE,
    CONSTRAINT role_resource_types_resource_type_fkey
        FOREIGN KEY (resource_type)
        REFERENCES rajtigo.resource_types (reference_id)
        ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS rajtigo.role_grants (
    user_id       VARCHAR(1024) NOT NULL,
    role          INTEGER       NOT NULL,
    resource_type INTEGER       NULL,
    resource_id   TEXT          NULL,
    granted_at    TIMESTAMPTZ   NOT NULL,
    -- Discriminates a grant's scoping for uniqueness/lookup purposes, since
    -- (resource_type, resource_id) can't be used directly: Postgres treats
    -- every NULL as distinct, so two "global" grants of the same role to the
    -- same user wouldn't collide. ':' for a global grant,
    -- '<resource_type>:<resource_id>' for a scoped one.
    resource_key  TEXT GENERATED ALWAYS AS (
                      COALESCE(resource_type::TEXT, '') || ':' ||
                      COALESCE(resource_id, '')
                  ) STORED,
    CONSTRAINT role_grants_pkey PRIMARY KEY (role, user_id, resource_key),
    CONSTRAINT role_grants_role_fkey
        FOREIGN KEY (role)
        REFERENCES rajtigo.roles (reference_id)
        ON DELETE CASCADE,
    CONSTRAINT role_grants_resource_type_fkey
        FOREIGN KEY (resource_type)
        REFERENCES rajtigo.resource_types (reference_id)
        ON DELETE CASCADE
);

--rollback DROP TABLE IF EXISTS rajtigo.role_grants;
--rollback DROP TABLE IF EXISTS rajtigo.role_resource_types;
--rollback DROP TABLE IF EXISTS rajtigo.role_permissions;
--rollback DROP TABLE IF EXISTS rajtigo.roles;
--rollback DROP TABLE IF EXISTS rajtigo.permission_resource_types;
--rollback DROP TABLE IF EXISTS rajtigo.permissions;
--rollback DROP TABLE IF EXISTS rajtigo.resource_types;
--rollback DROP SCHEMA IF EXISTS rajtigo;