package com.expensetracker.family.application.port;

import java.util.UUID;

public interface RegisteredUserReader {
    boolean exists(UUID userId);
}
