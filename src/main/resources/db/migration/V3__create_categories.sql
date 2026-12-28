CREATE TABLE categories (
    id UUID PRIMARY KEY,
    scope VARCHAR(16) NOT NULL,
    user_id UUID REFERENCES users(id),
    family_group_id UUID REFERENCES family_groups(id),
    name VARCHAR(100) NOT NULL,
    type VARCHAR(16) NOT NULL CHECK (type IN ('INCOME', 'EXPENSE')),
    created_by UUID NOT NULL REFERENCES users(id),
    created_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT categories_owner CHECK (
        (scope = 'PERSONAL' AND user_id IS NOT NULL AND user_id = created_by AND family_group_id IS NULL)
        OR (scope = 'FAMILY' AND user_id IS NULL AND family_group_id IS NOT NULL)
    ),
    -- Reject surrounding Java Character.isWhitespace characters, as stripped by Category.
    CONSTRAINT categories_name CHECK (name <> '' AND name = btrim(name,
        U&'\0009\000A\000B\000C\000D\001C\001D\001E\001F\0020\1680\2000\2001\2002\2003\2004\2005\2006\2008\2009\200A\2028\2029\205F\3000')),
    UNIQUE (user_id, id, type),
    UNIQUE (family_group_id, id, type)
);

CREATE UNIQUE INDEX categories_personal_name_uq
    ON categories (user_id, type, lower(trim(name))) WHERE user_id IS NOT NULL;
CREATE UNIQUE INDEX categories_family_name_uq
    ON categories (family_group_id, type, lower(trim(name))) WHERE family_group_id IS NOT NULL;

CREATE FUNCTION protect_category_identity() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    IF (NEW.id, NEW.scope, NEW.user_id, NEW.family_group_id, NEW.created_by, NEW.created_at)
        IS DISTINCT FROM
       (OLD.id, OLD.scope, OLD.user_id, OLD.family_group_id, OLD.created_by, OLD.created_at) THEN
        RAISE EXCEPTION 'Category identity is immutable' USING ERRCODE = '23514';
    END IF;
    RETURN NEW;
END;
$$;

CREATE TRIGGER categories_immutable BEFORE UPDATE ON categories
    FOR EACH ROW EXECUTE FUNCTION protect_category_identity();
