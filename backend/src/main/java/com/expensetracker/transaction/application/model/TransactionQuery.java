package com.expensetracker.transaction.application.model;

import com.expensetracker.shared.domain.DateRange;
import com.expensetracker.shared.domain.TransactionType;
import com.expensetracker.transaction.domain.Transaction;

import java.util.Comparator;
import java.util.UUID;

public record TransactionQuery(TransactionType type, UUID categoryId, DateRange dates,
                               int page, int size, Sort sort) {
    /** Every primary order is followed by ascending UUID before pagination. */
    public enum Sort implements Comparator<Transaction> {
        DATE_DESC, DATE_ASC, AMOUNT_DESC, AMOUNT_ASC;

        @Override
        public int compare(Transaction left, Transaction right) {
            int primary = switch (this) {
                case DATE_DESC -> right.date().compareTo(left.date());
                case DATE_ASC -> left.date().compareTo(right.date());
                case AMOUNT_DESC -> right.amount().value().compareTo(left.amount().value());
                case AMOUNT_ASC -> left.amount().value().compareTo(right.amount().value());
            };
            if (primary != 0) return primary;
            // UUID.compareTo uses signed longs. Match the unsigned byte order of stored UUIDs.
            int high = Long.compareUnsigned(left.id().getMostSignificantBits(), right.id().getMostSignificantBits());
            return high != 0 ? high : Long.compareUnsigned(left.id().getLeastSignificantBits(),
                    right.id().getLeastSignificantBits());
        }
    }

    public TransactionQuery {
        if (page < 0 || size < 1 || size > 100) {
            throw new IllegalArgumentException("Invalid pagination");
        }
        if (dates == null) dates = new DateRange(null, null);
        if (sort == null) sort = Sort.DATE_DESC;
    }

    public static TransactionQuery of(TransactionType type, UUID categoryId, DateRange dates,
                                      Integer page, Integer size, Sort sort) {
        return new TransactionQuery(type, categoryId, dates, page == null ? 0 : page, size == null ? 20 : size, sort);
    }

    public boolean matches(Transaction entry) {
        return (type == null || entry.type() == type)
                && (categoryId == null || entry.categoryId().equals(categoryId))
                && dates.contains(entry.date());
    }
}
