package com.xiaofanpu.app;

import org.json.JSONArray;
import org.json.JSONObject;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NavigableMap;
import java.util.TreeMap;

/** Calendar days use the same Shanghai date keys as the cooking log, never UTC timestamps. */
final class CookingStats {
    enum Range {
        WEEK("本周"), MONTH("本月"), YEAR("本年"), ALL("全部");

        final String label;
        Range(String label) { this.label = label; }

        LocalDate start(LocalDate date) {
            switch (this) {
                case WEEK: return date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
                case MONTH: return date.withDayOfMonth(1);
                case YEAR: return date.withDayOfYear(1);
                default: throw new IllegalStateException("All history has no fixed start");
            }
        }

        LocalDate shift(LocalDate first, int offset) {
            switch (this) {
                case WEEK: return first.plusWeeks(offset);
                case MONTH: return first.plusMonths(offset);
                case YEAR: return first.plusYears(offset);
                default: throw new IllegalStateException("All history is not pageable");
            }
        }
    }

    static final String[] CATEGORIES = {
            RecipeRepository.MEAL_CATEGORY_MEAT, RecipeRepository.MEAL_CATEGORY_VEGETABLE,
            RecipeRepository.MEAL_CATEGORY_SOUP, "其他"
    };

    static final class Dish {
        final String id;
        final String name;
        final Recipe recipe;
        final int category;

        Dish(String id, String name) {
            this.id = id;
            recipe = RecipeRepository.getRecipeById(id);
            this.name = recipe != null ? recipe.name : name.isEmpty() ? id : name;
            String type = recipe == null ? "其他" : RecipeRepository.mealCategoryForRecipe(recipe);
            int index = 0;
            while (index < CATEGORIES.length - 1 && !CATEGORIES[index].equals(type)) index++;
            category = index;
        }
    }

    static class Mix {
        final int[] counts = new int[CATEGORIES.length];
        int totalCount;

        void add(int category) {
            counts[category]++;
            totalCount++;
        }

        // Largest remainders keep displayed shares at 100%, even for equal thirds.
        int[] percentages() {
            int[] result = new int[counts.length];
            if (totalCount == 0) return result;
            int[] remainder = new int[counts.length];
            int left = 100;
            for (int i = 0; i < counts.length; i++) {
                result[i] = 100 * counts[i] / totalCount;
                remainder[i] = 100 * counts[i] % totalCount;
                left -= result[i];
            }
            while (left-- > 0) {
                int highest = 0;
                for (int i = 1; i < counts.length; i++) {
                    if (remainder[i] > remainder[highest]) highest = i;
                }
                result[highest]++;
                remainder[highest] = -1;
            }
            return result;
        }
    }

    static final class Report extends Mix {
        final Range range;
        final LocalDate start;
        final LocalDate end;
        final NavigableMap<LocalDate, Mix> bars = new TreeMap<>();
        final HashMap<String, Integer> recipeCounts = new HashMap<>();
        final HashMap<String, String> recipeNames = new HashMap<>();
        final HashMap<String, Integer> vegetableCounts = new HashMap<>();
        final HashMap<String, Integer> meatCounts = new HashMap<>();
        int cookDayCount;
        int longestStreak;

        Report(Range range, LocalDate start, LocalDate end) {
            this.range = range;
            this.start = start;
            this.end = end;
            if (range == Range.WEEK) {
                for (int i = 0; i < 7; i++) bars.put(start.plusDays(i), new Mix());
            } else if (range == Range.YEAR) {
                for (int i = 0; i < 12; i++) bars.put(start.plusMonths(i), new Mix());
            }
        }

        void addDay(LocalDate date, Map<String, Dish> dishes) {
            cookDayCount++;
            LocalDate bucket = range == Range.YEAR ? date.withDayOfMonth(1)
                    : range == Range.ALL ? date.withDayOfYear(1) : date;
            Mix bar = bars.computeIfAbsent(bucket, key -> new Mix());
            for (Dish dish : dishes.values()) {
                add(dish.category);
                bar.add(dish.category);
                recipeNames.put(dish.id, dish.name);
                recipeCounts.merge(dish.id, 1, Integer::sum);
            }
        }

        int dayCount(LocalDate date) {
            Mix mix = bars.get(date);
            return mix == null ? 0 : mix.totalCount;
        }

        List<String> ranked(HashMap<String, Integer> counts) {
            List<String> keys = new ArrayList<>(counts.keySet());
            keys.sort((a, b) -> {
                int byCount = Integer.compare(counts.get(b), counts.get(a));
                if (byCount != 0) return byCount;
                int byName = recipeNames.getOrDefault(a, a).compareTo(recipeNames.getOrDefault(b, b));
                return byName != 0 ? byName : a.compareTo(b);
            });
            return keys;
        }
    }

    final LocalDate today;
    final LocalDate earliest;
    final int currentStreak;
    final int weekCookDays;
    private final NavigableMap<LocalDate, Map<String, Dish>> days = new TreeMap<>();

    CookingStats(JSONArray logs, LocalDate today) {
        this.today = today;
        Map<String, Dish> catalog = new HashMap<>();
        for (int i = 0; i < logs.length(); i++) {
            JSONObject log = logs.optJSONObject(i);
            if (log == null || !isCookedStatus(log.optString("status"))) continue;
            String id = log.optString("recipeId", "").trim();
            if (id.isEmpty()) continue;
            try {
                LocalDate date = LocalDate.parse(logDateKey(log));
                if (date.getYear() < 1 || date.isAfter(today)) continue;
                Dish dish = catalog.computeIfAbsent(id, key -> new Dish(key, log.optString("recipeName", "")));
                // A checked recipe is one event per day, even after a local/cloud merge.
                days.computeIfAbsent(date, key -> new LinkedHashMap<>()).put(id, dish);
            } catch (DateTimeParseException ignored) {
                // An invalid legacy date cannot be assigned to a calendar cell.
            }
        }
        earliest = days.isEmpty() ? today : days.firstKey();
        weekCookDays = days.tailMap(Range.WEEK.start(today), true).size();
        int streak = 0;
        while (days.containsKey(today.minusDays(streak))) streak++;
        currentStreak = streak;
    }

    static boolean isCookedStatus(String status) {
        return status == null || status.isEmpty() || "cooked".equals(status);
    }

    static String logDateKey(JSONObject log) {
        String date = log.optString("date", "");
        return date.isEmpty() ? log.optString("dateKey", "") : date;
    }

    List<Dish> dishes(LocalDate date) {
        Map<String, Dish> entries = days.get(date);
        return entries == null ? Collections.emptyList() : new ArrayList<>(entries.values());
    }

    List<LocalDate> recordedDays(Report report) {
        return new ArrayList<>(days.subMap(report.start, true, report.end, true).descendingKeySet());
    }

    int countOn(LocalDate date) {
        Map<String, Dish> entries = days.get(date);
        return entries == null ? 0 : entries.size();
    }

    Report report(Range range, LocalDate anchor) {
        LocalDate first = range == Range.ALL ? earliest : range.start(anchor);
        LocalDate last = range == Range.ALL ? today : range.shift(first, 1).minusDays(1);
        Report report = new Report(range, first, last);
        LocalDate previous = null;
        int streak = 0;
        for (Map.Entry<LocalDate, Map<String, Dish>> day : days.subMap(first, true, last, true).entrySet()) {
            LocalDate date = day.getKey();
            report.addDay(date, day.getValue());
            streak = previous != null && previous.plusDays(1).equals(date) ? streak + 1 : 1;
            report.longestStreak = Math.max(report.longestStreak, streak);
            previous = date;
        }
        for (Map.Entry<String, Integer> item : report.recipeCounts.entrySet()) {
            Recipe recipe = RecipeRepository.getRecipeById(item.getKey());
            if (recipe == null) continue;
            addIngredients(recipe, item.getValue(), VEGETABLE_KEYWORDS, report.vegetableCounts);
            addIngredients(recipe, item.getValue(), MEAT_KEYWORDS, report.meatCounts);
        }
        return report;
    }

    private static void addIngredients(Recipe recipe, int times, String[][] keywords, Map<String, Integer> counts) {
        HashSet<String> matched = new HashSet<>();
        for (Pantry.Amount staple : recipe.staples) {
            for (String[] keyword : keywords) {
                if ("笋".equals(keyword[0]) && "莴笋".equals(staple.name)) continue;
                if (staple.name.contains(keyword[0]) && matched.add(keyword[1])) {
                    counts.merge(keyword[1], times, Integer::sum);
                }
            }
        }
    }

    private static final String[][] VEGETABLE_KEYWORDS = new String[][]{
            {"西兰花", "西兰花"},
            {"番茄", "番茄"},
            {"西红柿", "番茄"},
            {"土豆", "土豆"},
            {"茄子", "茄子"},
            {"菌菇", "菌菇"},
            {"香菇", "香菇"},
            {"平菇", "平菇"},
            {"蘑菇", "蘑菇"},
            {"芋头", "芋头"},
            {"白菜", "白菜"},
            {"包菜", "包菜"},
            {"洋葱", "洋葱"},
            {"红椒", "红椒"},
            {"尖椒", "尖椒"},
            {"莲藕", "莲藕"},
            {"腐竹", "腐竹"},
            {"豇豆", "豇豆"},
            {"油菜", "油菜"},
            {"西葫芦", "西葫芦"},
            {"黄瓜", "黄瓜"},
            {"笋", "笋"},
            {"莴笋", "莴笋"},
            {"木耳", "木耳"},
            {"菠菜", "菠菜"},
            {"生菜", "生菜"},
            {"豆芽", "豆芽"},
            {"南瓜", "南瓜"},
            {"豆干", "豆干"},
            {"豆皮", "豆皮"},
            {"玉米", "玉米"},
            {"胡萝卜", "胡萝卜"},
            {"辣椒", "辣椒"},
            {"青椒", "青椒"},
            {"蒜苗", "蒜苗"}
    };
    private static final String[][] MEAT_KEYWORDS = new String[][]{
            {"鸡翅", "鸡翅"},
            {"鸡肉", "鸡肉"},
            {"鸭肉", "鸭肉"},
            {"兔肉", "兔肉"},
            {"牛肉", "牛肉"},
            {"猪肉", "猪肉"},
            {"猪里脊", "猪肉"},
            {"五花肉", "猪肉"},
            {"排骨", "排骨"},
            {"肥肠", "肥肠"},
            {"鱼片", "鱼"},
            {"整鱼", "鱼"},
            {"鱼头", "鱼头"},
            {"鲈鱼", "鱼"},
            {"带鱼", "鱼"},
            {"鲤鱼", "鱼"},
            {"黔鱼", "鱼"},
            {"鲜虾", "虾"},
            {"猪肉丸", "猪肉"}
    };
}
