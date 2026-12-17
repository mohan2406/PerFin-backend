
-- INITIAL TABLES

CREATE TABLE app_user (
    app_user_id UUID PRIMARY KEY DEFAULT  gen_random_uuid(),
    name VARCHAR(100) NOT NULL,
    email VARCHAR(255) NOT NULL UNIQUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    modified_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE transaction_type (
    transaction_type_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    type_name VARCHAR(100) NOT NULL UNIQUE,

    CONSTRAINT chk_type_name
        CHECK ( type_name IN ('INCOME', 'EXPENSE') )
);

CREATE TABLE transaction_category (
    transaction_category_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    app_user_id UUID NOT NULL,
    transaction_type_id UUID NOT NULL,
    category_name VARCHAR(100) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    modified_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_app_user
        FOREIGN KEY (app_user_id)
            REFERENCES app_user(app_user_id),
    CONSTRAINT fk_transaction_type
        FOREIGN KEY (transaction_type_id)
            REFERENCES transaction_type(transaction_type_id),
    CONSTRAINT chk_category_name_not_empty
        CHECK ( TRIM(category_name) <> '' )
);

CREATE TABLE transaction (
    transaction_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    app_user_id UUID NOT NULL,
    transaction_type_id UUID NOT NULL,
    transaction_category_id UUID NOT NULL,
    amount NUMERIC(15, 2) NOT NULL,
    description VARCHAR(500),
    date DATE NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    modified_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_app_user
        FOREIGN KEY (app_user_id)
            REFERENCES app_user(app_user_id),
    CONSTRAINT fk_transaction_type
        FOREIGN KEY (transaction_type_id)
            REFERENCES transaction_type(transaction_type_id),
    CONSTRAINT fk_transaction_category
        FOREIGN KEY (transaction_category_id)
            REFERENCES transaction_category(transaction_category_id),
    CONSTRAINT chk_amount_positive
        CHECK ( amount > 0 )
);

-- UNIQUE INDEXES

CREATE UNIQUE INDEX uq_category_user_type_name
    ON transaction_category (app_user_id, transaction_type_id, LOWER(category_name));


-- TRIGGERS

CREATE FUNCTION update_modified_at()
RETURNS TRIGGER AS $update_modified_at$
BEGIN
    NEW.modified_at = CURRENT_TIMESTAMP;
    RETURN NEW;
END;
$update_modified_at$ LANGUAGE plpgsql;


CREATE TRIGGER trg_app_user_modified_at
    BEFORE UPDATE ON app_user
    FOR EACH ROW
    EXECUTE FUNCTION update_modified_at();

CREATE TRIGGER trg_transaction_category_modified_at
    BEFORE UPDATE ON transaction_category
    FOR EACH ROW
    EXECUTE FUNCTION update_modified_at();

CREATE TRIGGER trg_transaction_modified_at
    BEFORE UPDATE ON transaction
    FOR EACH ROW
    EXECUTE FUNCTION update_modified_at();
