package com.expensetracker.family.controller;

import jakarta.validation.constraints.NotBlank;

public record InviteMemberRequest(@NotBlank String invitedUserId) {}
