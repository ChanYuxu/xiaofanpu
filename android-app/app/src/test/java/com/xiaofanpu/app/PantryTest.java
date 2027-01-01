package com.xiaofanpu.app;

import org.junit.Test;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;

import static org.junit.Assert.*;

public class PantryTest {
    private final Pantry stock = new Pantry(RecipeRepository.FALLBACK_RECIPES);

    private Recipe recipe(String id) {
        return RecipeRepository.getRecipeById(id);
    }

    @Test public void everyDishHasItsOwnStepsAndMeasuredStaples() {
        HashSet<String> ids = new HashSet<>();
        HashSet<String> instructions = new HashSet<>();
        for (Recipe dish : RecipeRepository.FALLBACK_RECIPES) {
            assertTrue(ids.add(dish.id));
            assertTrue(dish.name, dish.steps.length >= 3);
            assertTrue(dish.name, instructions.add(Arrays.toString(dish.steps)));
            assertTrue(dish.name, dish.staples.length > 0);
            HashSet<String> names = new HashSet<>();
            for (Pantry.Amount a : dish.staples) {
                assertTrue(dish.name, names.add(a.name));
                assertTrue(a.quantity > 0);
                assertEquals(a.unit, stock.unit(a.name));
            }
        }
        assertEquals(85, ids.size());
        assertTrue(Arrays.toString(recipe("steamed-egg").steps).contains("蒸"));
        assertFalse(Arrays.toString(recipe("steamed-egg").steps).contains("炒"));
    }

    @Test public void legacyNamesAreNotAssumedToSupplyUnlimitedQuantities() throws Exception {
        stock.migrate("鸡蛋、西红柿 土豆，番茄、青椒2个 猪肉 0.5 斤");
        assertEquals(5, stock.sorted().size());
        assertEquals(250, stock.get("猪肉").quantity);
        assertEquals(2, stock.get("青椒").quantity);
        Pantry.Match match = stock.match(recipe("tomato-egg"), "");
        assertEquals(2, match.unmeasured.size());
        assertTrue(match.used.isEmpty());
        assertEquals(stock.encode(), Pantry.encode(Pantry.decode(stock.encode())));
        assertEquals(3, stock.match(recipe("green-pepper-potato-pork-shreds"), "").recipe.staples.length);
    }

    @Test public void partialMatchesAndSeasoningsNeverCountAsComplete() {
        stock.migrate("土豆2个、盐、蒜、鸡蛋干");
        assertEquals(2, stock.match(recipe("green-pepper-potato-pork-shreds"), "").missing.size());
        assertEquals(1, stock.match(recipe("steamed-egg"), "").missing.size());
        assertTrue(stock.match(recipe("shredded-potato"), "").missing.isEmpty());
        assertEquals(1, stock.match(recipe("garlic-broccoli"), "").missing.size());
        assertTrue(stock.ranked(RecipeRepository.FALLBACK_RECIPES, "").get(0).missing.isEmpty());
    }

    @Test public void weeklyTotalsSubtractOnlyMatchingUnitsOnce() {
        stock.migrate("西红柿1个、鸡蛋3个");
        List<Pantry.Amount> needs = Pantry.requirements(Arrays.asList(
                recipe("tomato-egg"), recipe("tomato-egg-soup")));
        assertEquals(2, needs.size());
        assertEquals(3, stock.shortfall(needs.get(0)));
        assertEquals(2, stock.shortfall(needs.get(1)));
        stock.put(stock.parse("番茄200克"));
        assertEquals(-1, stock.shortfall(needs.get(0)));
    }

    @Test public void logUndoRestoresTheActualQuantityAndDatesEvenAfterRestock() throws Exception {
        stock.put(new Pantry.Amount("西红柿", 1, "个", "2026-01-01", "2026-01-05"));
        stock.put(stock.parse("鸡蛋6个"));
        Pantry.Match match = stock.match(recipe("tomato-egg"), "2026-01-03");
        assertEquals(1, match.missing.size());
        assertEquals(0, match.priority);
        assertEquals(1, stock.match(recipe("tomato-egg"), "2026-01-05").priority);
        String delta = Pantry.encode(match.used);
        stock.deduct(match.used);
        assertNull(stock.get("番茄"));
        assertEquals(3, stock.get("鸡蛋").quantity);
        stock.put(stock.parse("鸡蛋5个"));
        stock.restore(Pantry.decode(delta));
        assertEquals(8, stock.get("鸡蛋").quantity);
        assertEquals(1, stock.get("番茄").quantity);
        assertEquals("2026-01-05", stock.get("番茄").useBy);
    }

    @Test public void shoppingWeekStartsOnNextMondayAndHasSevenDates() {
        assertEquals(1, Pantry.nextMonday(java.util.Calendar.SUNDAY));
        assertEquals(7, Pantry.nextMonday(java.util.Calendar.MONDAY));
        assertEquals(3, Pantry.nextMonday(java.util.Calendar.FRIDAY));
        for (int i = 0; i < 14; i++) {
            Recipe[] menu = RecipeRepository.recipesForMealPlan(RecipeRepository.mealPlanForDayOffset(i));
            for (int j = 0; j < menu.length; j++) {
                assertEquals(menu[j].name, RecipeRepository.mealCategoryForIndex(j),
                        RecipeRepository.mealCategoryForRecipe(menu[j]));
            }
        }
    }

    @Test public void undoCannotMixUnitsAndLeaveOtherIngredientsHalfRestored() {
        stock.migrate("鸡蛋6个 番茄2个");
        Pantry.Match cooked = stock.match(recipe("tomato-egg"), "");
        stock.deduct(cooked.used);
        stock.put(stock.parse("西红柿500克"));
        assertThrows(IllegalArgumentException.class, () -> stock.restore(cooked.used));
        assertEquals(3, stock.get("鸡蛋").quantity);
        assertEquals(500, stock.get("番茄").quantity);
    }

    @Test public void notificationUsesEditedDayThenWeekAndHonorsAnEmptyDay() throws Exception {
        String date = "2027-01-04";
        org.json.JSONObject weekly = new org.json.JSONObject().put(date,
                new org.json.JSONObject().put("vegetable", "steamed-egg"));
        org.json.JSONObject edited = new org.json.JSONObject().put("date", date);
        assertTrue(MenuState.notification(edited, weekly, date).contains("蒸蛋"));
        edited.put("recipes", new org.json.JSONArray());
        assertEquals("今天还没有安排菜品", MenuState.notification(edited, weekly, date));
        edited.getJSONArray("recipes").put(new org.json.JSONObject().put("recipeId", "tomato-egg"));
        assertEquals("番茄炒蛋", MenuState.notification(edited, weekly, date));
        assertNull(MenuState.edited(edited, "2027-01-05"));
        assertNull(MenuState.edited(MenuState.read("{"), date));
    }

    @Test public void badInputCannotMakeStockNegativeOrPartiallyChangeIt() {
        assertThrows(IllegalArgumentException.class, () -> stock.parse("鸡蛋0个"));
        assertThrows(IllegalArgumentException.class, () -> stock.parse("鸡蛋1.5个"));
        stock.migrate("番茄2个 鸡蛋3个");
        Pantry.Match old = stock.match(recipe("tomato-egg"), "");
        stock.remove("鸡蛋");
        assertThrows(IllegalArgumentException.class, () -> stock.deduct(old.used));
        assertEquals(2, stock.get("番茄").quantity);
    }
}
