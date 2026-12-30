CREATE TABLE saving_pots (
    id UUID PRIMARY KEY,
    family_group_id UUID NOT NULL REFERENCES family_groups(id),
    name TEXT NOT NULL CHECK (name = btrim(name) AND name ~ '[^[:space:]]'),
    current_balance NUMERIC(19,2) NOT NULL CHECK (current_balance >= 0 AND current_balance <> 'NaN'::numeric),
    target_amount NUMERIC(19,2) CHECK (target_amount > 0 AND target_amount <> 'NaN'::numeric),
    created_by UUID NOT NULL REFERENCES users(id),
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL CHECK (updated_at >= created_at),
    status VARCHAR(16) NOT NULL CHECK (status IN ('ACTIVE', 'ARCHIVED')),
    version BIGINT NOT NULL DEFAULT 1 CHECK (version >= 1)
);

CREATE UNIQUE INDEX saving_pots_family_name_uq ON saving_pots (family_group_id, lower(btrim(name)));
CREATE INDEX saving_pots_family_status ON saving_pots (family_group_id, status);

CREATE TABLE saving_pot_movements (
    id UUID PRIMARY KEY,
    saving_pot_id UUID NOT NULL REFERENCES saving_pots(id),
    pot_version BIGINT NOT NULL CHECK (pot_version >= 1),
    previous_balance NUMERIC(19,2) NOT NULL CHECK (previous_balance >= 0 AND previous_balance <> 'NaN'::numeric),
    new_balance NUMERIC(19,2) NOT NULL CHECK (new_balance >= 0 AND new_balance <> 'NaN'::numeric),
    amount_changed NUMERIC(19,2) NOT NULL CHECK (
        amount_changed <> 0 AND amount_changed = new_balance - previous_balance),
    description TEXT,
    created_by UUID NOT NULL REFERENCES users(id),
    created_at TIMESTAMPTZ NOT NULL,
    UNIQUE (saving_pot_id, pot_version)
);

CREATE INDEX saving_pot_history ON saving_pot_movements (saving_pot_id, created_at, id);

CREATE FUNCTION guard_saving_pot() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    IF TG_OP = 'DELETE' OR OLD.status = 'ARCHIVED' THEN
        RAISE EXCEPTION 'Saving pot is read only' USING ERRCODE = '23514';
    END IF;
    IF (NEW.id, NEW.family_group_id, NEW.created_by, NEW.created_at)
        IS DISTINCT FROM (OLD.id, OLD.family_group_id, OLD.created_by, OLD.created_at)
        OR NEW.updated_at < OLD.updated_at OR NEW.version <> OLD.version + 1 THEN
        RAISE EXCEPTION 'Invalid saving pot update' USING ERRCODE = '23514';
    END IF;
    RETURN NEW;
END;
$$;

CREATE TRIGGER saving_pot_guard BEFORE UPDATE OR DELETE ON saving_pots
    FOR EACH ROW EXECUTE FUNCTION guard_saving_pot();

CREATE FUNCTION guard_pot_movement() RETURNS trigger LANGUAGE plpgsql AS $$
DECLARE
    pot saving_pots%ROWTYPE;
    prior NUMERIC(19,2);
BEGIN
    IF TG_OP <> 'INSERT' THEN
        RAISE EXCEPTION 'Movement history is immutable' USING ERRCODE = '23514';
    END IF;
    SELECT * INTO STRICT pot FROM saving_pots WHERE id = NEW.saving_pot_id FOR UPDATE;
    SELECT new_balance INTO prior FROM saving_pot_movements
        WHERE saving_pot_id = pot.id ORDER BY pot_version DESC LIMIT 1;
    IF pot.status <> 'ACTIVE' OR pot.version <> NEW.pot_version OR pot.updated_at <> NEW.created_at
        OR pot.current_balance <> NEW.new_balance OR coalesce(prior, 0) <> NEW.previous_balance
        OR (pot.version = 1 AND pot.created_by <> NEW.created_by) THEN
        RAISE EXCEPTION 'Inconsistent movement' USING ERRCODE = '23514';
    END IF;
    RETURN NEW;
END;
$$;

CREATE TRIGGER saving_pot_movement_guard BEFORE INSERT OR UPDATE OR DELETE ON saving_pot_movements
    FOR EACH ROW EXECUTE FUNCTION guard_pot_movement();

-- Defer the pair check so the application can flush the pot before appending its movement.
CREATE FUNCTION require_pot_movement() RETURNS trigger LANGUAGE plpgsql AS $$
DECLARE
    prior NUMERIC(19,2) := 0;
BEGIN
    IF TG_OP = 'UPDATE' THEN prior := OLD.current_balance; END IF;
    IF NEW.current_balance <> prior AND NOT EXISTS (
        SELECT 1 FROM saving_pot_movements WHERE saving_pot_id = NEW.id AND pot_version = NEW.version
            AND previous_balance = prior AND new_balance = NEW.current_balance
    ) THEN
        RAISE EXCEPTION 'Missing saving pot movement' USING ERRCODE = '23514';
    END IF;
    RETURN NULL;
END;
$$;

CREATE CONSTRAINT TRIGGER saving_pot_pair AFTER INSERT OR UPDATE ON saving_pots
    DEFERRABLE INITIALLY DEFERRED FOR EACH ROW EXECUTE FUNCTION require_pot_movement();
