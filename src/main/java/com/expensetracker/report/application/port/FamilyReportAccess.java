package com.expensetracker.report.application.port;

import java.util.UUID;

/** Require current membership on every read, including archived family history. */
public interface FamilyReportAccess {
    void requireRead(UUID actor, UUID familyId);
}
