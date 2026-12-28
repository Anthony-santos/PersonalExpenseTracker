package com.expensetracker.family.application.usecase;

import com.expensetracker.family.application.model.FamilyGroupResult;

import java.util.List;
import java.util.UUID;

public interface ListFamilyGroupsUseCase {
    List<FamilyGroupResult> execute(UUID actor);
}
