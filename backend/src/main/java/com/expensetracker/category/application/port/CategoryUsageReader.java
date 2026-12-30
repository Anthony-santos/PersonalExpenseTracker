package com.expensetracker.category.application.port;

import java.util.UUID;

public interface CategoryUsageReader {
    boolean isPersonalReferenced(UUID actor, UUID categoryId);

    boolean isFamilyReferenced(UUID familyId, UUID categoryId);
}
