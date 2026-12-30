package com.expensetracker.report.persistence;

import com.expensetracker.report.application.exception.ReportNotFoundException;
import com.expensetracker.report.application.exception.ReportQueryException;
import com.expensetracker.report.application.model.*;
import com.expensetracker.report.application.port.ReportQuery;
import com.expensetracker.shared.domain.DateRange;
import com.expensetracker.shared.domain.TransactionType;
import jakarta.enterprise.context.ApplicationScoped;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.UUID;

@ApplicationScoped
public class PostgresReportQuery implements ReportQuery {
    private final DataSource source;

    public PostgresReportQuery(DataSource source) {
        this.source = source;
    }

    private static final String PERSONAL = """
            (t.user_id = ? or (t.scope = 'FAMILY' and t.created_by = ?))
            """;
    private static final String FAMILY = """
            t.family_group_id = ? and exists (select 1 from family_members m
                where m.family_group_id = t.family_group_id and m.user_id = ? and m.left_at is null)
            """;
    private static final String MONTHLY = """
            select coalesce(sum(amount) filter (where type = 'INCOME'), 0) as income,
                   coalesce(sum(amount) filter (where type = 'EXPENSE'), 0) as expenses
            from transactions t where t.date >= ? and t.date < ? and
            """;

    @Override
    public MonthlySummary personalMonthly(UUID actor, ReportMonth month) {
        return monthly(month, PERSONAL, actor, actor);
    }

    @Override
    public MonthlySummary familyMonthly(UUID actor, UUID family, ReportMonth month) {
        return monthly(month, FAMILY, family, actor);
    }

    private MonthlySummary monthly(ReportMonth month, String scope, UUID owner, UUID actor) {
        return read(MONTHLY + scope, rows -> {
            rows.next();
            return new MonthlySummary(month, rows.getBigDecimal("income"), rows.getBigDecimal("expenses"));
        }, month.startInclusive(), month.endExclusive(), owner, actor);
    }

    @Override
    public CategoryReport personalExpensesByCategory(UUID actor, ReportMonth month) {
        return categories(month, TransactionType.EXPENSE, PERSONAL, actor, actor);
    }

    @Override
    public CategoryReport familyByCategory(UUID actor, UUID family, ReportMonth month, TransactionType type) {
        return categories(month, type, FAMILY, family, actor);
    }

    private CategoryReport categories(ReportMonth month, TransactionType type, String scope, UUID owner, UUID actor) {
        // Mask before grouping. A membership history join would multiply rows on re-entry.
        String sql = """
                with scoped as (
                    select case when t.user_id is not null or exists (
                        select 1 from family_members m where m.family_group_id = t.family_group_id
                        and m.user_id = ? and m.left_at is null
                    ) then t.category_id end as category_id, t.amount
                    from transactions t where t.date >= ? and t.date < ? and t.type = ? and
                """ + scope + """
                )
                select s.category_id, c.name, sum(s.amount) as amount, sum(sum(s.amount)) over () as total
                from scoped s left join categories c on c.id = s.category_id
                group by s.category_id, c.name order by amount desc, s.category_id
                """;
        return read(sql, rows -> {
            var visible = new ArrayList<CategoryReport.Category>();
            BigDecimal total = BigDecimal.ZERO;
            BigDecimal restricted = BigDecimal.ZERO;
            while (rows.next()) {
                total = rows.getBigDecimal("total");
                var id = rows.getObject("category_id", UUID.class);
                var amount = rows.getBigDecimal("amount");
                if (id == null) restricted = amount;
                else visible.add(new CategoryReport.Category(id, rows.getString("name"), amount));
            }
            return new CategoryReport(month, type, total, restricted, visible);
        }, actor, month.startInclusive(), month.endExclusive(), type.name(), owner, actor);
    }

    @Override
    public SavingPotReport familySavingPots(UUID actor, UUID family) {
        return read("""
                select t.id, name, status, current_balance, target_amount,
                       round(current_balance * 100 / target_amount, 2) as progress,
                       case when target_amount is not null then greatest(target_amount - current_balance, 0) end as remaining,
                       coalesce(sum(current_balance) filter (where status = 'ACTIVE') over (), 0) as active
                from saving_pots t where
                """ + FAMILY + " order by name, t.id", rows -> {
            var pots = new ArrayList<SavingPotReport.Pot>();
            BigDecimal active = BigDecimal.ZERO;
            while (rows.next()) {
                active = rows.getBigDecimal("active");
                pots.add(new SavingPotReport.Pot(rows.getObject("id", UUID.class), rows.getString("name"),
                        "ARCHIVED".equals(rows.getString("status")), rows.getBigDecimal("current_balance"),
                        rows.getBigDecimal("target_amount"), rows.getBigDecimal("progress"), rows.getBigDecimal("remaining")));
            }
            return new SavingPotReport(active, pots);
        }, family, actor);
    }

    @Override
    public BalanceEvolution balanceEvolution(UUID actor, UUID family, UUID pot, DateRange range) {
        return read("""
                select h.created_at, h.previous_balance, h.new_balance,
                       sum(greatest(h.amount_changed, 0)) over () as increases,
                       sum(greatest(-h.amount_changed, 0)) over () as withdrawals
                from saving_pots t left join saving_pot_movements h on h.saving_pot_id = t.id
                  and h.created_at >= (cast(coalesce(cast(? as date), '-infinity') as timestamp) AT TIME ZONE 'UTC')
                  and h.created_at < (cast(coalesce(cast(? as date) + 1, 'infinity') as timestamp) AT TIME ZONE 'UTC')
                where t.id = ? and
                """ + FAMILY + " order by h.created_at, h.pot_version", rows -> {
            if (!rows.next()) throw new ReportNotFoundException();
            var points = new ArrayList<BalanceEvolution.Point>();
            var increases = rows.getBigDecimal("increases");
            var withdrawals = rows.getBigDecimal("withdrawals");
            do {
                var time = rows.getTimestamp("created_at");
                if (time != null) points.add(new BalanceEvolution.Point(time.toInstant(),
                        rows.getBigDecimal("previous_balance"), rows.getBigDecimal("new_balance")));
            } while (rows.next());
            return new BalanceEvolution(increases, withdrawals, points);
        }, range.startDate(), range.endDate(), pot, family, actor);
    }

    private interface Projection<T> {
        T map(ResultSet rows) throws SQLException;
    }

    private <T> T read(String sql, Projection<T> projection, Object... values) {
        try (var connection = source.getConnection(); var statement = connection.prepareStatement(sql)) {
            for (int i = 0; i < values.length; i++) statement.setObject(i + 1, values[i]);
            try (var rows = statement.executeQuery()) {
                return projection.map(rows);
            }
        } catch (SQLException failure) {
            throw new ReportQueryException();
        }
    }
}
