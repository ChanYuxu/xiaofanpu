package com.xiaofanpu.app;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

final class MenuState {
    static final String PREFS = "xiaofanpu";
    static final String TODAY = "today_push_state";
    static final String WEEK = "week_plan_overrides";
    static final String[] SLOTS = {"meat", "vegetable", "soup"};

    static JSONObject read(String value) {
        try {
            return new JSONObject(value);
        } catch (JSONException ignored) {
            return new JSONObject();
        }
    }

    static Recipe[] forDay(JSONObject week, String date, int offset) {
        Recipe[] result = RecipeRepository.recipesForMealPlan(RecipeRepository.mealPlanForDayOffset(offset));
        JSONObject override = week.optJSONObject(date);
        if (override != null) {
            for (int i = 0; i < SLOTS.length; i++) {
                Recipe dish = RecipeRepository.getRecipeById(override.optString(SLOTS[i]));
                if (dish != null) result[i] = dish;
            }
        }
        return result;
    }

    // null means no usable edits for this date. An intentionally empty menu must stay empty.
    static Recipe[] edited(JSONObject state, String date) {
        if (!date.equals(state.optString("date"))) return null;
        JSONArray items = state.optJSONArray("recipes");
        if (items == null) return null;
        List<Recipe> rows = new ArrayList<>();
        for (int i = 0; i < items.length(); i++) {
            JSONObject item = items.optJSONObject(i);
            if (item == null) continue;
            Recipe dish = RecipeRepository.getRecipeById(item.optString("recipeId"));
            if (dish != null) rows.add(dish);
        }
        return items.length() > 0 && rows.isEmpty() ? null : rows.toArray(new Recipe[0]);
    }

    static String notification(JSONObject state, JSONObject week, String date) {
        Recipe[] today = edited(state, date);
        if (today == null) today = forDay(week, date, 0);
        if (today.length == 0) return "今天还没有安排菜品";
        List<String> names = new ArrayList<>();
        for (Recipe recipe : today) names.add(recipe.name);
        return String.join("、", names);
    }
}
