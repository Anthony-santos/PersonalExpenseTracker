package com.expensetracker.report.persistence;

import com.expensetracker.report.application.exception.ReportNotFoundException;
import com.expensetracker.report.application.model.ReportMonth;
import com.expensetracker.shared.domain.DateRange;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.YearMonth;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PostgresReportQueryTest {
    private final UUID actor = UUID.randomUUID();
    private final ReportMonth month = new ReportMonth(YearMonth.of(2026, 12));
    private final ResultSet rows = mock(ResultSet.class);
    private final PreparedStatement statement = mock(PreparedStatement.class);
    private final DataSource source = mock(DataSource.class);
    private final PostgresReportQuery query = new PostgresReportQuery(source);

    @BeforeEach
    void prepare() throws Exception {
        var connection = mock(Connection.class);
        when(source.getConnection()).thenReturn(connection);
        when(connection.prepareStatement(anyString())).thenReturn(statement);
        when(statement.executeQuery()).thenReturn(rows);
    }

    @Test
    void mapsRestrictedAmountWithoutReadingItsName() throws Exception {
        when(rows.next()).thenReturn(true, false);
        when(rows.getBigDecimal("total")).thenReturn(BigDecimal.TEN);
        when(rows.getBigDecimal("amount")).thenReturn(BigDecimal.TEN);
        var result = query.personalExpensesByCategory(actor, month);
        assertEquals(new BigDecimal("10.00"), result.restrictedTotal());
        assertTrue(result.visibleCategories().isEmpty());
        verify(rows, never()).getString("name");
        verify(statement).setObject(2, month.startInclusive());
        verify(statement).setObject(3, month.endExclusive());
        verify(statement).setObject(6, actor);
    }

    @Test
    void emptySelectionsDefaultToZero() {
        assertEquals(new BigDecimal("0.00"), query.personalExpensesByCategory(actor, month).total());
        assertEquals(new BigDecimal("0.00"), query.familySavingPots(actor, UUID.randomUUID()).totalActiveBalance());
    }

    @Test
    void distinguishesMissingPotFromEmptyHistory() throws Exception {
        var family = UUID.randomUUID();
        var pot = UUID.randomUUID();
        var range = new DateRange(null, null);
        assertThrows(ReportNotFoundException.class, () -> query.balanceEvolution(actor, family, pot, range));
        when(rows.next()).thenReturn(true, false);
        when(rows.getBigDecimal(anyString())).thenReturn(BigDecimal.ZERO);
        assertTrue(query.balanceEvolution(actor, family, pot, range).points().isEmpty());
    }
}
