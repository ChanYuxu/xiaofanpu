package com.xiaofanpu.app;

import java.util.Calendar;
import java.util.TimeZone;

public final class RecipeRepository {
    private static final TimeZone CHINA_TZ = TimeZone.getTimeZone("Asia/Shanghai");
    public static final String MEAL_CATEGORY_MEAT = "荤菜";
    public static final String MEAL_CATEGORY_VEGETABLE = "素菜";
    public static final String MEAL_CATEGORY_SOUP = "汤菜";

    public static final class MealPlan {
        public final String id;
        public final String name;
        public final String meatRecipeId;
        public final String vegetableRecipeId;
        public final String soupRecipeId;

        private MealPlan(
                String id,
                String name,
                String meatRecipeId,
                String vegetableRecipeId,
                String soupRecipeId
        ) {
            this.id = id;
            this.name = name;
            this.meatRecipeId = meatRecipeId;
            this.vegetableRecipeId = vegetableRecipeId;
            this.soupRecipeId = soupRecipeId;
        }
    }

    public static final Recipe[] FALLBACK_RECIPES = Cookbook.all();

    private static final MealPlan[] MEAL_PLANS = new MealPlan[]{
            new MealPlan("set-01", "回锅肉 + 蒜蓉西兰花 + 紫菜蛋花汤", "twice-cooked-pork", "garlic-broccoli", "seaweed-egg-drop-soup"),
            new MealPlan("set-02", "宫保鸡丁 + 清炒油菜 + 西红柿鸡蛋汤", "kung-pao-chicken", "stir-fried-rapeseed", "tomato-egg-soup"),
            new MealPlan("set-03", "清蒸鲈鱼 + 手撕包菜 + 玉米胡萝卜杂蔬汤", "steamed-bass", "hand-torn-cabbage", "mixed-vegetable-soup"),
            new MealPlan("set-04", "可乐鸡翅 + 酸辣土豆丝 + 平菇汤", "cola-chicken-wing", "shredded-potato", "oyster-mushroom-soup"),
            new MealPlan("set-05", "红烧肉 + 清炒白菜 + 酸辣豆皮汤", "braised-pork-belly", "stir-fried-cabbage", "hot-sour-tofu-skin-soup"),
            new MealPlan("set-06", "水煮鱼 + 蚝油生菜 + 黄瓜皮蛋汤", "boiled-fish", "oyster-lettuce", "cucumber-century-egg-soup"),
            new MealPlan("set-07", "三杯鸡 + 清炒西葫芦 + 蘑菇汤", "three-cup-chicken", "stir-fried-zucchini", "mushroom-soup"),
            new MealPlan("set-08", "鱼香肉丝 + 凉拌黄瓜 + 煎蛋蔬菜汤", "yuxiang-pork-shreds", "cucumber-salad", "fried-egg-vegetable-soup"),
            new MealPlan("set-09", "啤酒鸭 + 清炒笋片 + 南瓜芋头煲", "beer-duck", "bamboo-shoot-stir-fry", "pumpkin-taro-pot"),
            new MealPlan("set-10", "油焖虾 + 清炒菠菜 + 玉米胡萝卜排骨汤", "oil-braised-shrimp", "stir-fried-spinach", "corn-carrot-rib-soup"),
            new MealPlan("set-11", "红烧带鱼 + 凉拌木耳 + 圆子豆腐汤", "braised-hairtail", "black-fungus-salad", "meatball-tofu-soup"),
            new MealPlan("set-12", "红烧鸡块 + 清炒豆芽 + 黄瓜皮蛋汤", "braised-chicken-pieces", "stir-fried-bean-sprouts", "cucumber-century-egg-soup"),
            new MealPlan("set-13", "肉末茄子 + 凉拌腐竹 + 紫菜蛋花汤", "minced-pork-eggplant", "cold-tofu-skin", "seaweed-egg-drop-soup"),
            new MealPlan("set-14", "酸菜鱼 + 蒸蛋 + 玉米胡萝卜杂蔬汤", "sauerkraut-fish", "steamed-egg", "mixed-vegetable-soup"),
            new MealPlan("set-15", "干锅排骨 + 清炒南瓜 + 西红柿鸡蛋汤", "dry-pot-ribs", "stir-fried-pumpkin", "tomato-egg-soup"),
            new MealPlan("set-16", "白灼虾 + 红烧芋头 + 酸辣豆皮汤", "poached-shrimp", "braised-taro", "hot-sour-tofu-skin-soup"),
            new MealPlan("set-17", "芙蓉鸡片 + 凉拌藕片 + 平菇汤", "hibiscus-chicken-slices", "lotus-root-slices", "oyster-mushroom-soup"),
            new MealPlan("set-18", "粉蒸排骨 + 素炒菌菇 + 西红柿鸡蛋汤", "steamed-ribs", "stir-fried-mushrooms", "tomato-egg-soup"),
            new MealPlan("set-19", "红烧狮子头 + 蚝油生菜 + 蘑菇汤", "braised-lion-head", "oyster-lettuce", "mushroom-soup"),
            new MealPlan("set-20", "盐焗鸡 + 凉拌莴笋 + 玉米胡萝卜杂蔬汤", "salt-baked-chicken", "lettuce-stem-salad", "mixed-vegetable-soup"),
            new MealPlan("set-21", "红烧鲤鱼 + 干煸豇豆 + 煎蛋蔬菜汤", "braised-carp", "dry-fried-yardlong-beans", "fried-egg-vegetable-soup"),
            new MealPlan("set-22", "干锅鸡 + 凉拌黄瓜 + 紫菜蛋花汤", "dry-pot-chicken", "cucumber-salad", "seaweed-egg-drop-soup"),
            new MealPlan("set-23", "家常麻婆豆腐 + 蒜蓉西兰花 + 玉米胡萝卜排骨汤", "mapo-tofu-light", "garlic-broccoli", "corn-carrot-rib-soup"),
            new MealPlan("set-24", "木须肉 + 清炒菠菜 + 南瓜芋头煲", "moo-shu-pork", "stir-fried-spinach", "pumpkin-taro-pot"),
            new MealPlan("set-25", "青椒土豆肉丝 + 凉拌木耳 + 蘑菇汤", "green-pepper-potato-pork-shreds", "black-fungus-salad", "mushroom-soup"),
            new MealPlan("set-26", "蚂蚁上树 + 清炒油菜 + 黄瓜皮蛋汤", "ants-climb-tree", "stir-fried-rapeseed", "cucumber-century-egg-soup"),
            new MealPlan("set-27", "干锅虾 + 凉拌腐竹 + 西红柿鸡蛋汤", "dry-pot-shrimp", "cold-tofu-skin", "tomato-egg-soup"),
            new MealPlan("set-28", "干锅肥肠 + 清炒西葫芦 + 玉米胡萝卜杂蔬汤", "dry-pot-intestine", "stir-fried-zucchini", "mixed-vegetable-soup"),
            new MealPlan("set-29", "大盘鸡 + 蚝油生菜 + 酸辣豆皮汤", "big-plate-chicken", "oyster-lettuce", "hot-sour-tofu-skin-soup"),
            new MealPlan("set-30", "烤黔鱼 + 清炒白菜 + 煎蛋蔬菜汤", "roasted-qian-fish", "stir-fried-cabbage", "fried-egg-vegetable-soup"),
            new MealPlan("set-31", "水煮肉片 + 蒜蓉西兰花 + 紫菜蛋花汤", "boiled-pork-slices", "garlic-broccoli", "seaweed-egg-drop-soup"),
            new MealPlan("set-32", "鲜锅兔 + 凉拌黄瓜 + 蘑菇汤", "rabbit-hot-pot", "cucumber-salad", "mushroom-soup"),
            new MealPlan("set-33", "梅菜扣肉 + 手撕包菜 + 黄瓜皮蛋汤", "preserved-veg-pork", "hand-torn-cabbage", "cucumber-century-egg-soup"),
            new MealPlan("set-34", "咕噜肉 + 清炒豆芽 + 西红柿鸡蛋汤", "sweet-sour-pork", "stir-fried-bean-sprouts", "tomato-egg-soup"),
            new MealPlan("set-35", "辣子鸡丁 + 红烧茄子 + 平菇汤", "spicy-chicken-cubes", "braised-eggplant", "oyster-mushroom-soup"),
            new MealPlan("set-36", "剁椒鱼头 + 蒸蛋 + 南瓜芋头煲", "chopped-chili-fish-head", "steamed-egg", "pumpkin-taro-pot"),
            new MealPlan("set-37", "尖椒肉丝 + 清炒笋片 + 玉米胡萝卜杂蔬汤", "pepper-pork-shreds", "bamboo-shoot-stir-fry", "mixed-vegetable-soup"),
            new MealPlan("set-38", "京酱肉丝 + 凉拌莴笋 + 紫菜蛋花汤", "jingjiang-pork-shreds", "lettuce-stem-salad", "seaweed-egg-drop-soup"),
            new MealPlan("set-39", "什锦肉丝 + 小炒豆干 + 酸辣豆皮汤", "mixed-pork-shreds", "stir-fried-tofu-slices", "hot-sour-tofu-skin-soup"),
            new MealPlan("set-40", "蒜泥白肉 + 凉拌藕片 + 西红柿鸡蛋汤", "garlic-pork-slices", "lotus-root-slices", "tomato-egg-soup"),
            new MealPlan("set-41", "青椒炝拌鸡 + 清炒土豆片 + 蘑菇汤", "green-pepper-chicken-salad", "stir-fried-potato", "mushroom-soup"),
            new MealPlan("set-42", "椒麻鸡 + 地三鲜 + 黄瓜皮蛋汤", "peppercorn-chicken", "disanxian", "cucumber-century-egg-soup")
    };

    private static boolean isType(String type, String... values) {
        for (String value : values) {
            if (value.equals(type)) {
                return true;
            }
        }

        return false;
    }

    private RecipeRepository() {
    }

    public static MealPlan todayMealPlan() {
        return mealPlanForDayOffset(0);
    }

    public static MealPlan mealPlanById(String id) {
        if (id == null || id.isEmpty()) {
            return null;
        }

        for (MealPlan mealPlan : MEAL_PLANS) {
            if (mealPlan.id.equals(id)) {
                return mealPlan;
            }
        }

        return null;
    }

    public static MealPlan mealPlanForDayOffset(int offset) {
        Calendar calendar = Calendar.getInstance(CHINA_TZ);
        calendar.add(Calendar.DAY_OF_YEAR, offset);
        int day = calendar.get(Calendar.DAY_OF_YEAR);
        int year = calendar.get(Calendar.YEAR);
        int index = (year * 37 + day * 17) % MEAL_PLANS.length;
        return MEAL_PLANS[index];
    }

    public static MealPlan nextMealPlan(MealPlan current) {
        int index = 0;

        if (current != null) {
            for (int i = 0; i < MEAL_PLANS.length; i += 1) {
                if (MEAL_PLANS[i].id.equals(current.id)) {
                    index = i;
                    break;
                }
            }
        }

        return MEAL_PLANS[(index + 1) % MEAL_PLANS.length];
    }

    public static Recipe[] recipesForMealPlan(MealPlan mealPlan) {
        MealPlan source = mealPlan == null ? todayMealPlan() : mealPlan;
        return new Recipe[]{
                recipeOrFirstInCategory(getRecipeById(source.meatRecipeId), MEAL_CATEGORY_MEAT),
                recipeOrFirstInCategory(getRecipeById(source.vegetableRecipeId), MEAL_CATEGORY_VEGETABLE),
                recipeOrFirstInCategory(getRecipeById(source.soupRecipeId), MEAL_CATEGORY_SOUP)
        };
    }

    public static String mealCategoryForIndex(int index) {
        if (index == 0) {
            return MEAL_CATEGORY_MEAT;
        }

        if (index == 1) {
            return MEAL_CATEGORY_VEGETABLE;
        }

        return MEAL_CATEGORY_SOUP;
    }

    public static Recipe nextRecipeInMealCategory(Recipe current, String category, String[] excludedIds) {
        int start = indexOfRecipe(current == null ? "" : current.id);

        for (int offset = 1; offset <= FALLBACK_RECIPES.length; offset += 1) {
            int candidateIndex = (Math.max(start, -1) + offset) % FALLBACK_RECIPES.length;
            Recipe candidate = FALLBACK_RECIPES[candidateIndex];

            if (category.equals(mealCategoryForRecipe(candidate)) && !containsId(excludedIds, candidate.id)) {
                return candidate;
            }
        }

        return current;
    }

    public static String mealCategoryForRecipe(Recipe recipe) {
        if (recipe == null) {
            return MEAL_CATEGORY_VEGETABLE;
        }

        String type = recipe.type;

        if (isType(type, "soup")) {
            return MEAL_CATEGORY_SOUP;
        }

        if (isType(type, "pork", "chicken", "duck", "fish", "seafood", "big")) {
            return MEAL_CATEGORY_MEAT;
        }

        if (isType(type, "vegetable", "egg")) {
            return MEAL_CATEGORY_VEGETABLE;
        }

        if (isType(type, "cold")) {
            return isMeatColdDish(recipe.id) ? MEAL_CATEGORY_MEAT : MEAL_CATEGORY_VEGETABLE;
        }

        String text = recipe.id + " " + recipe.name + " " + recipe.summary;

        if (text.contains("汤") || text.contains("煲") || text.contains("炖")) {
            return MEAL_CATEGORY_SOUP;
        }

        if (text.contains("肉") || text.contains("鸡") || text.contains("鸭")
                || text.contains("鱼") || text.contains("虾") || text.contains("排骨")
                || text.contains("肥肠") || text.contains("兔")) {
            return MEAL_CATEGORY_MEAT;
        }

        return MEAL_CATEGORY_VEGETABLE;
    }

    private static Recipe recipeOrFirstInCategory(Recipe recipe, String category) {
        if (recipe != null) {
            return recipe;
        }

        for (Recipe candidate : FALLBACK_RECIPES) {
            if (category.equals(mealCategoryForRecipe(candidate))) {
                return candidate;
            }
        }

        return FALLBACK_RECIPES[0];
    }

    private static int indexOfRecipe(String recipeId) {
        for (int index = 0; index < FALLBACK_RECIPES.length; index += 1) {
            if (FALLBACK_RECIPES[index].id.equals(recipeId)) {
                return index;
            }
        }

        return -1;
    }

    private static boolean containsId(String[] ids, String candidateId) {
        if (ids == null) {
            return false;
        }

        for (String id : ids) {
            if (candidateId.equals(id)) {
                return true;
            }
        }

        return false;
    }

    static String menuCategory(Recipe recipe) {
        if ("tomato-egg".equals(recipe.id) || "stir-fried-tofu-slices".equals(recipe.id)
                || "mapo-tofu-light".equals(recipe.id)) return "豆蛋";
        switch (recipe.type) {
            case "big": return "大菜/干锅";
            case "pork": return "肉类热菜";
            case "chicken":
            case "duck": return "鸡鸭禽类";
            case "fish":
            case "seafood": return "鱼虾水产";
            case "vegetable": return "蔬菜素菜";
            case "egg": return "豆蛋";
            case "cold": return "凉菜";
            case "soup": return "汤煲";
            default: return "其他";
        }
    }

    // Same-category images are documented in docs/image-sources.md.
    static boolean hasIllustrativePhoto(Recipe recipe) {
        return ILLUSTRATIVE_PHOTOS.contains(recipe.id);
    }

    private static final java.util.Set<String> ILLUSTRATIVE_PHOTOS = new java.util.HashSet<>(java.util.Arrays.asList(
            "bamboo-shoot-stir-fry", "braised-carp", "braised-chicken-pieces",
            "braised-taro", "cold-tofu-skin", "colorful-chicken-cubes",
            "cucumber-century-egg-soup", "dry-fried-yardlong-beans", "dry-pot-chicken",
            "dry-pot-intestine", "dry-pot-ribs", "egg-tofu",
            "fried-egg-vegetable-soup", "green-pepper-chicken-salad", "green-pepper-potato-pork-shreds",
            "hot-sour-tofu-skin-soup", "lotus-root-slices", "meatball-tofu-soup",
            "minced-pork-eggplant", "mixed-pork-shreds", "mixed-vegetable-soup",
            "moo-shu-pork", "oyster-lettuce", "oyster-mushroom-soup",
            "pepper-pork-shreds", "pumpkin-taro-pot", "rabbit-hot-pot",
            "roasted-qian-fish", "seaweed-egg-drop-soup", "shiitake-chicken-stew",
            "sour-radish-duck-soup", "steamed-intestine", "stir-fried-bean-sprouts",
            "stir-fried-cabbage", "stir-fried-mushrooms", "stir-fried-potato",
            "stir-fried-pumpkin", "stir-fried-rapeseed", "stir-fried-spinach",
            "stir-fried-tofu-slices", "stir-fried-zucchini"
    ));

    private static boolean isMeatColdDish(String id) {
        return "garlic-pork-slices".equals(id)
                || "green-pepper-chicken-salad".equals(id)
                || "colorful-chicken-cubes".equals(id)
                || "peppercorn-chicken".equals(id);
    }

    public static Recipe todayRecipe() {
        Calendar calendar = Calendar.getInstance(CHINA_TZ);
        int day = calendar.get(Calendar.DAY_OF_YEAR);
        return FALLBACK_RECIPES[day % FALLBACK_RECIPES.length];
    }

    public static Recipe nextRecipe(Recipe current) {
        int index = 0;

        for (int i = 0; i < FALLBACK_RECIPES.length; i += 1) {
            if (FALLBACK_RECIPES[i].id.equals(current.id)) {
                index = i;
                break;
            }
        }

        return FALLBACK_RECIPES[(index + 1) % FALLBACK_RECIPES.length];
    }

    public static Recipe withDetails(Recipe recipe) {
        Recipe localRecipe = getRecipeById(recipe.id);

        if (localRecipe == null) {
            return recipe;
        }

        return new Recipe(
                valueOrFallback(recipe.id, localRecipe.id),
                valueOrFallback(recipe.name, localRecipe.name),
                valueOrFallback(recipe.summary, localRecipe.summary),
                valueOrFallback(recipe.cookTime, localRecipe.cookTime),
                valueOrFallback(recipe.difficulty, localRecipe.difficulty),
                valueOrFallback(recipe.servings, localRecipe.servings),
                listOrFallback(recipe.tags, localRecipe.tags),
                listOrFallback(recipe.ingredients, localRecipe.ingredients),
                listOrFallback(recipe.steps, localRecipe.steps),
                valueOrFallback(recipe.imageUrl, localRecipe.imageUrl),
                imageOrFallback(recipe.imageResId, localRecipe.imageResId),
                valueOrFallback(recipe.tip, localRecipe.tip),
                localRecipe.type,
                localRecipe.staples
        );
    }

    public static Recipe getRecipeById(String id) {
        for (Recipe recipe : FALLBACK_RECIPES) {
            if (recipe.id.equals(id)) {
                return recipe;
            }
        }

        return null;
    }

    private static String valueOrFallback(String value, String fallback) {
        return value == null || value.trim().isEmpty() ? fallback : value;
    }

    private static String[] listOrFallback(String[] values, String[] fallback) {
        return values == null || values.length == 0 ? fallback : values;
    }

    private static int imageOrFallback(int imageResId, int fallback) {
        return imageResId == 0 ? fallback : imageResId;
    }
}
