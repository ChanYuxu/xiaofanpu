package com.xiaofanpu.app;

import org.json.JSONObject;
import org.json.JSONArray;

import java.util.ArrayList;
import java.util.List;

public class Recipe {
    public final String id;
    public final String name;
    public final String summary;
    public final String cookTime;
    public final String difficulty;
    public final String servings;
    public final String[] tags;
    public final String[] ingredients;
    public final String[] steps;
    public final String imageUrl;
    public final int imageResId;
    public final String tip;
    final String type;
    final Pantry.Amount[] staples;

    public Recipe(String id, String name, String summary, String cookTime, String difficulty, String tip) {
        this(
                id,
                name,
                summary,
                cookTime,
                difficulty,
                "",
                new String[0],
                new String[0],
                new String[0],
                "",
                R.drawable.recipe_default,
                tip
        );
    }

    public Recipe(
            String id,
            String name,
            String summary,
            String cookTime,
            String difficulty,
            String servings,
            String[] tags,
            String[] ingredients,
            String[] steps,
            int imageResId,
            String tip
    ) {
        this(id, name, summary, cookTime, difficulty, servings, tags, ingredients, steps, "", imageResId, tip);
    }

    public Recipe(
            String id,
            String name,
            String summary,
            String cookTime,
            String difficulty,
            String servings,
            String[] tags,
            String[] ingredients,
            String[] steps,
            String imageUrl,
            int imageResId,
            String tip
    ) {
        this(id, name, summary, cookTime, difficulty, servings, tags, ingredients, steps, imageUrl,
                imageResId, tip, "", new Pantry.Amount[0]);
    }

    Recipe(String id, String name, String summary, String cookTime, String difficulty, String servings,
           String[] tags, String[] ingredients, String[] steps, String imageUrl, int imageResId,
           String tip, String type, Pantry.Amount[] staples) {
        this.type = type;
        this.staples = staples;
        this.id = id;
        this.name = name;
        this.summary = summary;
        this.cookTime = cookTime;
        this.difficulty = difficulty;
        this.servings = servings;
        this.tags = normalize(tags);
        this.ingredients = normalize(ingredients);
        this.steps = normalize(steps);
        this.imageUrl = imageUrl == null ? "" : imageUrl.trim();
        this.imageResId = imageResId;
        this.tip = tip;
    }

    public static Recipe fromJson(JSONObject object) {
        return new Recipe(
                object.optString("id"),
                object.optString("name"),
                object.optString("summary"),
                object.optString("cookTime"),
                object.optString("difficulty"),
                object.optString("servings"),
                readList(object, "tags"),
                readList(object, "ingredients"),
                readList(object, "steps"),
                object.optString("imageUrl"),
                0,
                object.optString("tip")
        );
    }

    private static String[] readList(JSONObject object, String key) {
        JSONArray array = object.optJSONArray(key);

        if (array == null) {
            return splitTextList(object.optString(key));
        }

        List<String> items = new ArrayList<>();

        for (int index = 0; index < array.length(); index += 1) {
            String item = array.optString(index).trim();

            if (!item.isEmpty()) {
                items.add(item);
            }
        }

        return items.toArray(new String[0]);
    }

    private static String[] splitTextList(String text) {
        String value = text == null ? "" : text.trim();

        if (value.isEmpty()) {
            return new String[0];
        }

        String[] rawItems = value.split("\\r?\\n|；|;");
        List<String> items = new ArrayList<>();

        for (String rawItem : rawItems) {
            String item = rawItem.trim();

            if (!item.isEmpty()) {
                items.add(item);
            }
        }

        return items.toArray(new String[0]);
    }

    private static String[] normalize(String[] values) {
        if (values == null || values.length == 0) {
            return new String[0];
        }

        List<String> items = new ArrayList<>();

        for (String value : values) {
            String item = value == null ? "" : value.trim();

            if (!item.isEmpty()) {
                items.add(item);
            }
        }

        return items.toArray(new String[0]);
    }
}
