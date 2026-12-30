CREATE TABLE transactions (
    id UUID PRIMARY KEY,
    scope VARCHAR(16) NOT NULL,
    user_id UUID REFERENCES users(id),
    family_group_id UUID REFERENCES family_groups(id),
    category_id UUID NOT NULL,
    description VARCHAR(255) NOT NULL,
    amount NUMERIC(19,2) NOT NULL CHECK (amount > 0 AND amount <> 'NaN'::numeric),
    type VARCHAR(16) NOT NULL CHECK (type IN ('INCOME', 'EXPENSE')),
    date DATE NOT NULL,
    created_by UUID NOT NULL REFERENCES users(id),
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL CHECK (updated_at >= created_at),
    CONSTRAINT transactions_owner CHECK (
        (scope = 'PERSONAL' AND user_id IS NOT NULL AND user_id = created_by AND family_group_id IS NULL)
        OR (scope = 'FAMILY' AND user_id IS NULL AND family_group_id IS NOT NULL)
    ),
    CONSTRAINT transactions_description CHECK (description <> '' AND description = btrim(description,
        U&'\0009\000A\000B\000C\000D\001C\001D\001E\001F\0020\1680\2000\2001\2002\2003\2004\2005\2006\2008\2009\200A\2028\2029\205F\3000')),
    -- Exactly one owner is present, so MATCH SIMPLE skips only the inactive path.
    CONSTRAINT transactions_personal_category_fk FOREIGN KEY (user_id, category_id, type)
        REFERENCES categories (user_id, id, type) ON UPDATE RESTRICT ON DELETE RESTRICT,
    CONSTRAINT transactions_family_category_fk FOREIGN KEY (family_group_id, category_id, type)
        REFERENCES categories (family_group_id, id, type) ON UPDATE RESTRICT ON DELETE RESTRICT
);

CREATE INDEX transactions_personal_date ON transactions (user_id, date DESC, id) WHERE user_id IS NOT NULL;
CREATE INDEX transactions_family_date ON transactions (family_group_id, date DESC, id) WHERE family_group_id IS NOT NULL;
CREATE INDEX transactions_family_author_date ON transactions (created_by, date) WHERE scope = 'FAMILY';
CREATE INDEX transactions_personal_category ON transactions (user_id, category_id, type) WHERE user_id IS NOT NULL;
CREATE INDEX transactions_family_category ON transactions (family_group_id, category_id, type) WHERE family_group_id IS NOT NULL;

CREATE FUNCTION protect_transaction_identity() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    IF (NEW.id, NEW.scope, NEW.user_id, NEW.family_group_id, NEW.created_by, NEW.created_at)
        IS DISTINCT FROM
       (OLD.id, OLD.scope, OLD.user_id, OLD.family_group_id, OLD.created_by, OLD.created_at) THEN
        RAISE EXCEPTION 'Transaction identity is immutable' USING ERRCODE = '23514';
    END IF;
    RETURN NEW;
END;
$$;

CREATE TRIGGER transactions_immutable BEFORE UPDATE ON transactions
    FOR EACH ROW EXECUTE FUNCTION protect_transaction_identity();
