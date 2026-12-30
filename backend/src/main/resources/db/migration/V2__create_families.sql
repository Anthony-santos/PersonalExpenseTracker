CREATE TABLE family_groups (
    id UUID PRIMARY KEY,
    name TEXT NOT NULL CHECK (name ~ '[^[:space:]]'),
    created_by UUID NOT NULL REFERENCES users(id),
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL CHECK (updated_at >= created_at),
    status VARCHAR(16) NOT NULL CHECK (status IN ('ACTIVE', 'ARCHIVED'))
);

CREATE TABLE family_members (
    id UUID PRIMARY KEY,
    family_group_id UUID NOT NULL REFERENCES family_groups(id),
    user_id UUID NOT NULL REFERENCES users(id),
    role VARCHAR(16) NOT NULL CHECK (role IN ('OWNER', 'MEMBER')),
    joined_at TIMESTAMPTZ NOT NULL,
    left_at TIMESTAMPTZ,
    CHECK (left_at IS NULL OR (left_at >= joined_at AND role = 'MEMBER'))
);

CREATE UNIQUE INDEX family_active_member ON family_members (family_group_id, user_id)
    WHERE left_at IS NULL;
CREATE UNIQUE INDEX family_active_owner ON family_members (family_group_id)
    WHERE left_at IS NULL AND role = 'OWNER';
CREATE INDEX family_members_by_user ON family_members (user_id, family_group_id) WHERE left_at IS NULL;

CREATE TABLE family_invitations (
    id UUID PRIMARY KEY,
    family_group_id UUID NOT NULL REFERENCES family_groups(id),
    invited_user_id UUID NOT NULL REFERENCES users(id),
    invited_by UUID NOT NULL REFERENCES users(id),
    status VARCHAR(16) NOT NULL CHECK (status IN ('PENDING', 'ACCEPTED', 'DECLINED', 'CANCELLED')),
    created_at TIMESTAMPTZ NOT NULL,
    responded_at TIMESTAMPTZ,
    CHECK ((status IN ('ACCEPTED', 'DECLINED')) = (responded_at IS NOT NULL)),
    CHECK (responded_at >= created_at)
);

CREATE UNIQUE INDEX family_pending_invitation ON family_invitations (family_group_id, invited_user_id)
    WHERE status = 'PENDING';
CREATE INDEX family_invitations_by_recipient ON family_invitations (invited_user_id, status);

-- The unique index enforces at most one owner. Check the lower bound after both
-- halves of creation or transfer have run, including removal of an old owner.
CREATE FUNCTION check_family_owner() RETURNS trigger LANGUAGE plpgsql AS $$
DECLARE
    family_id UUID;
BEGIN
    IF TG_TABLE_NAME = 'family_groups' THEN
        family_id := NEW.id;
    ELSE
        family_id := OLD.family_group_id;
    END IF;
    IF EXISTS (SELECT 1 FROM family_groups WHERE id = family_id AND status = 'ACTIVE')
       AND NOT EXISTS (SELECT 1 FROM family_members
                       WHERE family_group_id = family_id AND role = 'OWNER' AND left_at IS NULL) THEN
        RAISE EXCEPTION 'Active family requires an owner'
            USING ERRCODE = '23514', CONSTRAINT = 'family_requires_owner';
    END IF;
    RETURN NULL;
END;
$$;

CREATE CONSTRAINT TRIGGER family_owner_on_group
    AFTER INSERT OR UPDATE ON family_groups DEFERRABLE INITIALLY DEFERRED
    FOR EACH ROW EXECUTE FUNCTION check_family_owner();

CREATE CONSTRAINT TRIGGER family_owner_on_member
    AFTER UPDATE OR DELETE ON family_members DEFERRABLE INITIALLY DEFERRED
    FOR EACH ROW EXECUTE FUNCTION check_family_owner();
