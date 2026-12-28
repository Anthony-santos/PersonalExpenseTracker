package com.expensetracker.family.application.model;

import com.expensetracker.family.domain.FamilyGroup;
import com.expensetracker.family.domain.FamilyInvitation;

public record ReceivedInvitation(FamilyGroup group, FamilyInvitation invitation) {}
