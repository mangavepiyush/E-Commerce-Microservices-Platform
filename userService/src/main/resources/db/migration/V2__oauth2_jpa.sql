CREATE TABLE userservice.oauth2_authorization
(
    id                            VARCHAR(255)  NOT NULL,
    registered_client_id          VARCHAR(255)  NULL,
    principal_name                VARCHAR(255)  NULL,
    authorization_grant_type      VARCHAR(255)  NULL,
    authorized_scopes             VARCHAR(1000) NULL,

    attributes                    TEXT NULL,

    state                         VARCHAR(500)  NULL,

    authorization_code_value      TEXT NULL,
    authorization_code_issued_at  DATETIME NULL,
    authorization_code_expires_at DATETIME NULL,
    authorization_code_metadata   TEXT NULL,

    access_token_value            TEXT NULL,
    access_token_issued_at        DATETIME NULL,
    access_token_expires_at       DATETIME NULL,
    access_token_metadata         TEXT NULL,
    access_token_type             VARCHAR(255) NULL,
    access_token_scopes           VARCHAR(1000) NULL,

    refresh_token_value           TEXT NULL,
    refresh_token_issued_at       DATETIME NULL,
    refresh_token_expires_at      DATETIME NULL,
    refresh_token_metadata        TEXT NULL,

    oidc_id_token_value           TEXT NULL,
    oidc_id_token_issued_at       DATETIME NULL,
    oidc_id_token_expires_at      DATETIME NULL,
    oidc_id_token_metadata        TEXT NULL,
    oidc_id_token_claims          TEXT NULL,

    user_code_value               TEXT NULL,
    user_code_issued_at           DATETIME NULL,
    user_code_expires_at          DATETIME NULL,
    user_code_metadata            TEXT NULL,

    device_code_value             TEXT NULL,
    device_code_issued_at         DATETIME NULL,
    device_code_expires_at        DATETIME NULL,
    device_code_metadata          TEXT NULL,

    CONSTRAINT pk_oauth2_authorization PRIMARY KEY (id)
);

CREATE TABLE userservice.oauth2_authorization_consent
(
    registered_client_id VARCHAR(255) NOT NULL,
    principal_name       VARCHAR(255) NOT NULL,
    authorities          VARCHAR(1000) NULL,

    CONSTRAINT pk_oauth2_authorization_consent
        PRIMARY KEY (registered_client_id, principal_name)
);

CREATE TABLE userservice.oauth2_client
(
    id                            VARCHAR(255) NOT NULL,
    client_id                     VARCHAR(255) NULL,
    client_id_issued_at           DATETIME NULL,
    client_secret                 VARCHAR(255) NULL,
    client_secret_expires_at      DATETIME NULL,
    client_name                   VARCHAR(255) NULL,
    client_authentication_methods VARCHAR(1000) NULL,
    authorization_grant_types     VARCHAR(1000) NULL,
    redirect_uris                 VARCHAR(1000) NULL,
    post_logout_redirect_uris     VARCHAR(1000) NULL,
    scopes                        VARCHAR(1000) NULL,

    client_settings               TEXT NULL,
    token_settings                TEXT NULL,

    CONSTRAINT pk_oauth2_client PRIMARY KEY (id)
);