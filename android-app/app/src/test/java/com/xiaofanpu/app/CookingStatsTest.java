package com.xiaofanpu.app;

import com.xiaofanpu.app.CookingStats.Range;
import com.xiaofanpu.app.CookingStats.Report;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Test;

import java.time.LocalDate;
import java.util.Arrays;

import static org.junit.Assert.*;

public class CookingStatsTest {
    private final LocalDate today = LocalDate.of(2027, 1, 1);
    private final JSONArray logs = new JSONArray();

    private JSONObject add(String date, String id) throws Exception {
        JSONObject log = new JSONObject().put("date", date).put("recipeId", id).put("status", "cooked");
        logs.put(log);
        return log;
    }

    @Test public void mondayWeekUsesBothYearsButMonthAndYearStartInJanuary() throws Exception {
        add("2026-12-27", "tomato-egg");
        add("2026-12-28", "tomato-egg");
        add("2026-12-31", "twice-cooked-pork");
        add("2027-01-01", "tomato-egg");
        add("2027-01-01", "seaweed-egg-drop-soup");
        CookingStats stats = new CookingStats(logs, today);
        Report week = stats.report(Range.WEEK, today);
        assertEquals(LocalDate.of(2026, 12, 28), week.start);
        assertEquals(LocalDate.of(2027, 1, 3), week.end);
        assertEquals(7, week.bars.size());
        assertEquals(3, stats.weekCookDays);
        assertEquals(3, week.cookDayCount);
        assertEquals(Arrays.asList(today, today.minusDays(1), today.minusDays(4)), stats.recordedDays(week));
        assertEquals(2, stats.countOn(today));
        assertEquals(0, stats.countOn(today.minusDays(2)));
        assertEquals(4, week.totalCount);
        assertEquals(3, week.recipeCounts.size());
        assertEquals(2, stats.currentStreak);
        assertArrayEquals(new int[]{1, 2, 1, 0}, week.counts);
        assertEquals(2, week.dayCount(today));
        assertEquals(2, stats.report(Range.MONTH, today).totalCount);
        assertEquals(2, stats.report(Range.YEAR, today).totalCount);
        assertEquals(5, stats.report(Range.ALL, today).totalCount);
    }

    @Test public void legacyDuplicatesInvalidAndUndoneAreNotExtraMeals() throws Exception {
        add("", "tomato-egg").put("dateKey", "2027-01-01").remove("status");
        add("2027-01-01", "tomato-egg");
        add("2027-01-01", "twice-cooked-pork").put("status", "skipped");
        add("2027-01-01", "   ");
        add("2027-01-02", "twice-cooked-pork");
        add("2026-02-29", "tomato-egg");
        add("2026-11-30", "retired").put("recipeName", "老菜谱");
        logs.put(JSONObject.NULL);
        CookingStats stats = new CookingStats(logs, today);
        Report all = stats.report(Range.ALL, today);
        assertEquals(2, all.totalCount);
        assertEquals(1, stats.dishes(today).size());
        assertEquals("番茄炒蛋", stats.dishes(today).get(0).name);
        assertEquals("老菜谱", stats.dishes(LocalDate.of(2026, 11, 30)).get(0).name);
        assertEquals(1, all.counts[3]);
        assertEquals(100, Arrays.stream(all.percentages()).sum());
    }

    @Test public void leapDayAndSixRowCalendarStayInTheirOwnMonths() throws Exception {
        add("2024-02-28", "tomato-egg");
        add("2024-02-29", "twice-cooked-pork");
        add("2024-03-01", "seaweed-egg-drop-soup");
        CookingStats stats = new CookingStats(logs, today);
        LocalDate leapDay = LocalDate.of(2024, 2, 29);
        Report feb = stats.report(Range.MONTH, leapDay);
        assertEquals(leapDay, feb.end);
        assertEquals(2, feb.longestStreak);
        assertEquals(1, feb.dayCount(leapDay));
        assertEquals(0, stats.currentStreak);
        assertEquals(3, stats.report(Range.YEAR, leapDay).longestStreak);
        assertEquals(1, stats.dishes(leapDay).size());
        assertTrue(stats.dishes(today).isEmpty());
        LocalDate september = Range.MONTH.shift(feb.start, 7);
        assertEquals(LocalDate.of(2024, 9, 30), stats.report(Range.MONTH, september).end);
        assertEquals(LocalDate.of(2023, 12, 1), Range.MONTH.shift(feb.start, -2));
    }

    @Test public void drillDownTotalsAndRankingsUseSameRecords() throws Exception {
        add("2026-02-01", "tomato-egg");
        add("2026-02-04", "tomato-egg");
        add("2026-02-04", "twice-cooked-pork");
        add("2026-12-30", "twice-cooked-pork");
        add("2027-01-01", "seaweed-egg-drop-soup");
        CookingStats stats = new CookingStats(logs, today);
        Report all = stats.report(Range.ALL, today);
        for (LocalDate date : all.bars.keySet()) {
            Report year = stats.report(Range.YEAR, date);
            assertEquals(12, year.bars.size());
            assertEquals(all.bars.get(date).totalCount, year.totalCount);
            for (LocalDate month : year.bars.keySet()) {
                Report grid = stats.report(Range.MONTH, month);
                assertArrayEquals(year.bars.get(month).counts, grid.counts);
                int sum = 0;
                for (LocalDate day = month; !day.isAfter(grid.end); day = day.plusDays(1)) {
                    assertEquals(stats.dishes(day).size(), grid.dayCount(day));
                    sum += grid.dayCount(day);
                }
                assertEquals(grid.totalCount, sum);
            }
        }
        Report feb = stats.report(Range.MONTH, LocalDate.of(2026, 2, 12));
        assertEquals("tomato-egg", feb.ranked(feb.recipeCounts).get(0));
        assertEquals(Integer.valueOf(2), feb.vegetableCounts.get("番茄"));
        assertEquals(Integer.valueOf(1), feb.meatCounts.get("猪肉"));
        assertFalse(stats.report(Range.WEEK, today).vegetableCounts.containsKey("番茄"));
    }

    @Test public void emptyAndEqualShares() throws Exception {
        CookingStats empty = new CookingStats(logs, today);
        for (Range range : Range.values()) {
            Report report = empty.report(range, today);
            assertEquals(0, report.cookDayCount);
            assertEquals(0, report.totalCount);
            assertEquals(0, Arrays.stream(report.percentages()).sum());
        }
        add("2027-01-01", "tomato-egg");
        add("2027-01-01", "twice-cooked-pork");
        add("2027-01-01", "seaweed-egg-drop-soup");
        CookingStats stats = new CookingStats(logs, today);
        assertEquals(100, Arrays.stream(stats.report(Range.MONTH, today).percentages()).sum());
    }
}
