-- Rename the version prefix to follow your existing Flyway sequence.
-- Product metadata only. Protocol config lives in SAS's oauth2_registered_client table.
create table client_metadata (
    client_id       varchar(100)  primary key,   -- = RegisteredClient.clientId
    owner_id        varchar(100)  not null,      -- IdentityForge user subject of the owner
    name            varchar(150)  not null,
    description     varchar(1000),
    logo_url        varchar(500),
    client_type     varchar(20)   not null,
    status          varchar(20)   not null,
    disabled_reason varchar(500),
    created_at      timestamptz   not null,
    updated_at      timestamptz   not null
);
create index idx_client_metadata_owner on client_metadata(owner_id);

-- ALSO REQUIRED: SAS tables oauth2_registered_client, oauth2_authorization (and
-- oauth2_authorization_consent). Copy the scripts from the spring-security-oauth2-authorization-server
-- jar (org/springframework/security/oauth2/server/authorization/...-schema.sql) into a separate
-- migration and, for PostgreSQL, change `blob` -> `bytea` and `datetime` -> `timestamp`.
