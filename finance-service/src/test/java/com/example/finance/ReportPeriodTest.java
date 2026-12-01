package com.example.finance;
import com.example.finance.stats.ReportPeriod.*;
import com.example.finance.stats.ReportPeriod;
import com.example.finance.common.ApiException;
import java.time.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class ReportPeriodTest {
 @Test void monthToDateComparesEquivalentElapsedDays(){var s=ReportPeriod.resolve(Kind.MONTH,null,null,null,Compare.PREVIOUS,null,null,LocalDate.of(2026,11,15));assertEquals(LocalDate.of(2026,11,1),s.current().from());assertEquals(LocalDate.of(2026,11,15),s.current().to());assertTrue(s.current().partial());assertEquals(LocalDate.of(2026,10,15),s.previous().to());}
 @Test void completeMonthUsesWholePreviousCalendarMonth(){var s=ReportPeriod.resolve(Kind.MONTH,LocalDate.of(2024,3,31),null,null,Compare.PREVIOUS,null,null,LocalDate.of(2026,1,1));assertEquals(LocalDate.of(2024,2,29),s.previous().to());assertFalse(s.current().partial());}
 @Test void weekQuarterYearAndLeapYearAreCalendarAware(){var week=ReportPeriod.resolve(Kind.WEEK,LocalDate.of(2025,1,1),null,null,Compare.PREVIOUS,null,null,LocalDate.of(2026,1,1));assertEquals(LocalDate.of(2024,12,30),week.current().from());var q=ReportPeriod.resolve(Kind.QUARTER,LocalDate.of(2025,5,1),null,null,Compare.PREVIOUS,null,null,LocalDate.of(2026,1,1));assertEquals(LocalDate.of(2025,4,1),q.current().from());assertEquals(LocalDate.of(2025,3,31),q.previous().to());var leap=ReportPeriod.resolve(Kind.DAY,LocalDate.of(2024,2,29),null,null,Compare.YEAR,null,null,LocalDate.of(2026,1,1));assertEquals(LocalDate.of(2023,2,28),leap.previous().from());}
 @Test void customWindowsAndInvalidRanges(){var s=ReportPeriod.resolve(Kind.CUSTOM,null,LocalDate.of(2025,1,10),LocalDate.of(2025,1,12),Compare.PREVIOUS,null,null,LocalDate.of(2026,1,1));assertEquals(LocalDate.of(2025,1,7),s.previous().from());assertEquals(LocalDate.of(2025,1,9),s.previous().to());assertThrows(ApiException.class,()->ReportPeriod.resolve(Kind.CUSTOM,null,null,null,Compare.NONE,null,null,LocalDate.of(2026,1,1)));assertThrows(ApiException.class,()->ReportPeriod.resolve(Kind.DAY,LocalDate.of(2027,1,1),null,null,Compare.NONE,null,null,LocalDate.of(2026,1,1)));}
}
