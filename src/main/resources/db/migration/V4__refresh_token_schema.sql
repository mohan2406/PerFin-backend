CREATE TABLE refresh_token (
    refresh_token_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    app_user_id UUID NOT NULL,
    token_hash TEXT NOT NULL UNIQUE,
    family_id UUID NOT NULL,
    expires_at TIMESTAMPTZ NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    revoked_at TIMESTAMPTZ,
    replaced_by UUID,

    CONSTRAINT fk_app_user
        FOREIGN KEY (app_user_id)
            REFERENCES app_user(app_user_id),
    CONSTRAINT fk_refresh_token
        FOREIGN KEY (replaced_by)
            REFERENCES refresh_token(refresh_token_id)
);