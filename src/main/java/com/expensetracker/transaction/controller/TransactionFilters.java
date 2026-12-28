package com.expensetracker.transaction.controller;

import com.expensetracker.shared.controller.RequestIds;
import com.expensetracker.shared.domain.DateRange;
import com.expensetracker.shared.domain.TransactionType;
import com.expensetracker.transaction.application.model.TransactionQuery;
import jakarta.ws.rs.QueryParam;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.function.Function;

public class TransactionFilters {
    @QueryParam("type") List<String> type;
    @QueryParam("categoryId") List<String> categoryId;
    @QueryParam("startDate") List<String> startDate;
    @QueryParam("endDate") List<String> endDate;
    @QueryParam("page") List<String> page;
    @QueryParam("size") List<String> size;
    @QueryParam("sort") List<String> sort;

    TransactionQuery query() {
        var range = new DateRange(optional(startDate, TransactionFilters::parseDate),
                optional(endDate, TransactionFilters::parseDate));
        return TransactionQuery.of(optional(type, TransactionType::valueOf), optional(categoryId, RequestIds::parse),
                range, optional(page, Integer::valueOf), optional(size, Integer::valueOf),
                optional(sort, TransactionFilters::parseSort));
    }

    private static <T> T optional(List<String> values, Function<String, T> parse) {
        if (values == null || values.isEmpty()) return null;
        if (values.size() != 1) throw new IllegalArgumentException("Repeated transaction filter");
        return parse.apply(values.getFirst());
    }

    static LocalDate parseDate(String value) {
        if (value == null || value.length() != 10 || value.startsWith("0000")) {
            throw new IllegalArgumentException("Expected YYYY-MM-DD");
        }
        try {
            return LocalDate.parse(value);
        } catch (DateTimeParseException invalid) {
            throw new IllegalArgumentException("Invalid calendar date");
        }
    }

    private static TransactionQuery.Sort parseSort(String value) {
        return switch (value) {
            case "date,desc" -> TransactionQuery.Sort.DATE_DESC;
            case "date,asc" -> TransactionQuery.Sort.DATE_ASC;
            case "amount,desc" -> TransactionQuery.Sort.AMOUNT_DESC;
            case "amount,asc" -> TransactionQuery.Sort.AMOUNT_ASC;
            default -> throw new IllegalArgumentException("Invalid transaction sort");
        };
    }
}
