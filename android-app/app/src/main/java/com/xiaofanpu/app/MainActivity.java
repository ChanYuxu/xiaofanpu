package com.xiaofanpu.app;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.util.LruCache;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.List;
import java.util.Arrays;
import java.util.Set;
import android.widget.AutoCompleteTextView;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import android.app.DatePickerDialog;
import java.util.TimeZone;
import java.util.Calendar;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import com.xiaofanpu.app.CookingStats.Dish;
import com.xiaofanpu.app.CookingStats.Mix;
import com.xiaofanpu.app.CookingStats.Range;
import com.xiaofanpu.app.CookingStats.Report;

import static com.xiaofanpu.app.CookingStats.isCookedStatus;
import static com.xiaofanpu.app.CookingStats.logDateKey;

public class MainActivity extends Activity {
    private Range statsRange = Range.WEEK;
    private LocalDate statsAnchor;
    private CookingStats history;
    private boolean showAllDishes;
    private boolean showAllIngredients;

    private static final String KEY_API_BASE = "api_base";
    private static final String KEY_API_TOKEN = "api_token";
    private static final String KEY_USER_DISPLAY_NAME = "user_display_name";
    private static final String KEY_USER_LOGGED_IN = "user_logged_in";
    private static final String KEY_LOCAL_COOK_LOGS = "local_cook_logs";
    private static final String KEY_AVAILABLE_INGREDIENTS = "available_ingredients";
    private static final String KEY_AVAILABLE_INGREDIENTS_INITIALIZED = "available_ingredients_initialized";
    private static final String KEY_BOUGHT = "shopping_receipt";
    private static final int REQUEST_PHOTO = 401;
    private static final String KEY_FAVORITES = "favorite_ids";
    private static final String FAVORITES = "收藏";
    private DishPhotos dishPhotos;
    private String pendingPhotoId;
    private final Set<String> favorites = new HashSet<>();
    private static final int TAB_FRIDGE = 3;
    private static final int STOCK = 0;
    private static final int MATCHES = 1;
    private static final int SHOPPING = 2;
    private final Pantry pantry = new Pantry(RecipeRepository.FALLBACK_RECIPES);
    private int fridgePage = STOCK;
    private int foodFilter;
    private String activeDate;
    private final HashSet<String> deletingLogs = new HashSet<>();
    private static final String KEY_WEEK_PLAN_SHIFTS = "week_plan_shifts";
    private static final int TAB_TODAY = 0;
    private static final int TAB_USER = 1;
    private static final int TAB_SETTINGS = 2;
    private static final int INK = 0xff1c2a25;
    private static final int MUTED = 0xff64736d;
    private static final int GREEN = 0xff0c7351;
    private static final int MINT = 0xffe6f5ed;
    private static final int SURFACE = 0xfff4f7f5;
    private static final int RULE = 0xffe8eeea;
    private static final int WRAP = LinearLayout.LayoutParams.WRAP_CONTENT;
    private static final int FULL = LinearLayout.LayoutParams.MATCH_PARENT;
    private static final int MENU_PAGE_SIZE = 32;
    private static final int REQUEST_EXPORT_USER_DATA_CSV = 20260620;
    private static final String[] BALANCED_CATEGORIES = new String[]{
            RecipeRepository.MEAL_CATEGORY_MEAT,
            RecipeRepository.MEAL_CATEGORY_VEGETABLE,
            RecipeRepository.MEAL_CATEGORY_SOUP
    };
    private static final String[] WEEKDAY_LABELS = new String[]{
            "周日",
            "周一",
            "周二",
            "周三",
            "周四",
            "周五",
            "周六"
    };
    private static final String[] MENU_CATEGORIES = new String[]{
            "肉类热菜",
            "鸡鸭禽类",
            "鱼虾水产",
            "蔬菜素菜",
            "豆蛋",
            "凉菜",
            "汤煲",
            "大菜/干锅",
            "其他"
    };
    private static final TimeZone CHINA_TZ = TimeZone.getTimeZone("Asia/Shanghai");
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final ArrayList<Recipe> todayPushRecipes = new ArrayList<>();
    private final ArrayList<String> todayPushCategories = new ArrayList<>();
    private final HashSet<String> todayCookedRecipeIds = new HashSet<>();
    private final HashMap<String, String> balancedRecommendationOverrides = new HashMap<>();

    private SharedPreferences prefs;
    private ApiClient apiClient;
    private Recipe currentRecipe;
    private RecipeRepository.MealPlan currentMealPlan;
    private LinearLayout contentRoot;
    private ScrollView contentScrollView;
    private int selectedTab = TAB_TODAY;
    private boolean showingRecipeDetail = false;
    private int planDay = 0;
    private int detailReturnScroll;
    private String selectedMenuCategory = "";
    private final Map<String, ArrayList<Recipe>> menuGroups = new LinkedHashMap<>();
    private final Map<String, String> menuSearchIndex = new HashMap<>();
    private LinearLayout bottomBar;
    private LinearLayout menuFilters;
    private TextView detailCooked;
    private TextView ingredientSummary;
    private final ExecutorService photoExecutor = Executors.newFixedThreadPool(2);
    private final LruCache<Integer, Bitmap> photos = new LruCache<Integer, Bitmap>(12 * 1024 * 1024) {
        @Override
        protected int sizeOf(Integer id, Bitmap bitmap) {
            return bitmap.getByteCount();
        }
    };
    private String expandedBalancedRecommendationId = "";
    private int recipeDetailReturnTab = TAB_TODAY;
    private String menuSearchText = "";
    private int menuVisibleLimit = MENU_PAGE_SIZE;
    private boolean trackingBackSwipe = false;
    private float backSwipeStartX = 0f;
    private float backSwipeStartY = 0f;

    private LinearLayout menuListRoot;
    private LinearLayout ingredientRecommendationRoot;
    private LinearLayout statsChartRoot;
    private EditText menuSearchInput;
    private TextView reminderTime;
    private TextView reminderMode;
    private EditText apiBaseInput;
    private EditText apiTokenInput;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        prefs = getSharedPreferences(MenuState.PREFS, MODE_PRIVATE);
        activeDate = todayDateKey();
        dishPhotos = new DishPhotos(this);
        favorites.addAll(prefs.getStringSet(KEY_FAVORITES, Collections.emptySet()));
        if (savedInstanceState != null) pendingPhotoId = savedInstanceState.getString("pendingPhotoId");
        loadAvailableIngredients();
        refreshTodayCookedRecipeIds();
        resetTodayPushRecipes();
        loadApiClient();
        scheduleReminders();
        buildUi();
        if (getIntent().getBooleanExtra("openShopping", false)) openFridge(SHOPPING);
        else if (savedInstanceState != null && savedInstanceState.containsKey("statsRange")) {
            statsRange = Range.valueOf(savedInstanceState.getString("statsRange"));
            if (savedInstanceState.containsKey("statsAnchor")) {
                statsAnchor = LocalDate.ofEpochDay(savedInstanceState.getLong("statsAnchor"));
            }
            selectTab(TAB_SETTINGS);
        } else selectTab(TAB_TODAY);
        if (selectedTab != TAB_SETTINGS) fetchStats();
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putString("pendingPhotoId", pendingPhotoId);
        if (statsChartRoot != null) {
            out.putString("statsRange", statsRange.name());
            if (statsAnchor != null) out.putLong("statsAnchor", statsAnchor.toEpochDay());
        }
    }

    private void loadAvailableIngredients() {
        if (prefs.contains(Pantry.KEY)) {
            try {
                for (Pantry.Amount a : Pantry.decode(prefs.getString(Pantry.KEY, "[]"))) pantry.put(a);
                return;
            } catch (org.json.JSONException | IllegalArgumentException e) {
                toast("库存读取异常，已尝试恢复食材名称");
            }
        }
        pantry.migrate(prefs.getString(KEY_AVAILABLE_INGREDIENTS, ""));
        if (!prefs.contains(Pantry.KEY)) saveStock(prefs.edit()).apply();
    }

    private SharedPreferences.Editor saveStock(SharedPreferences.Editor edit) {
        balancedRecommendationOverrides.clear();
        expandedBalancedRecommendationId = "";
        return edit.putString(Pantry.KEY, pantry.encode())
                .putString(KEY_AVAILABLE_INGREDIENTS, pantry.names())
                .putBoolean(KEY_AVAILABLE_INGREDIENTS_INITIALIZED, true);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (activeDate != null && !activeDate.equals(todayDateKey())) {
            activeDate = todayDateKey();
            statsAnchor = null;
            planDay = 0;
            showingRecipeDetail = false;
            refreshTodayCookedRecipeIds();
            resetTodayPushRecipes();
            selectTab(selectedTab);
        }
    }

    @Override
    protected void onDestroy() {
        photoExecutor.shutdownNow();
        executor.shutdownNow();
        super.onDestroy();
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onBackPressed() {
        if (showingRecipeDetail) {
            returnFromRecipeDetail();
            return;
        }

        super.onBackPressed();
    }

    @SuppressLint("ClickableViewAccessibility")
    private void buildUi() {
        LinearLayout screen = new LinearLayout(this);
        screen.setOrientation(LinearLayout.VERTICAL);
        screen.setBackgroundColor(Color.WHITE);
        screen.setOnApplyWindowInsetsListener((view, insets) -> {
            if (Build.VERSION.SDK_INT >= 30) {
                android.graphics.Insets safe = insets.getInsets(android.view.WindowInsets.Type.systemBars()
                        | android.view.WindowInsets.Type.displayCutout() | android.view.WindowInsets.Type.ime());
                view.setPadding(safe.left, safe.top, safe.right, safe.bottom);
            } else {
                view.setPadding(insets.getSystemWindowInsetLeft(), insets.getSystemWindowInsetTop(),
                        insets.getSystemWindowInsetRight(), insets.getSystemWindowInsetBottom());
            }
            return insets;
        });

        contentScrollView = new ScrollView(this);
        contentScrollView.setOnTouchListener((view, event) -> handleBackSwipe(event));
        contentRoot = new LinearLayout(this);
        contentRoot.setOrientation(LinearLayout.VERTICAL);
        contentRoot.setPadding(dp(18), 0, dp(18), dp(28));
        contentRoot.setFocusableInTouchMode(true);
        contentScrollView.setVerticalScrollBarEnabled(false);
        contentScrollView.addView(contentRoot);
        screen.addView(contentScrollView, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1
        ));

        divider(screen);
        bottomBar = row();
        screen.addView(bottomBar, new LinearLayout.LayoutParams(FULL, WRAP));

        setContentView(screen);
    }

    private void selectTab(int tab) {
        selectTab(tab, 0);
    }

    private void selectTab(int tab, int scroll) {
        if (getCurrentFocus() instanceof EditText) hideKeyboard();
        selectedTab = tab;
        boolean settings = tab == TAB_SETTINGS && !showingRecipeDetail;
        // Only the statistics header extends through the usual content gutters.
        contentRoot.setClipToPadding(!settings);
        contentRoot.setClipChildren(!settings);
        contentRoot.requestFocus();
        contentRoot.removeAllViews();
        bottomBar.removeAllViews();
        detailCooked = null;
        menuListRoot = null;
        menuFilters = null;
        ingredientRecommendationRoot = null;
        ingredientSummary = null;
        statsChartRoot = null;
        history = null;
        menuSearchInput = null;
        reminderTime = null;
        reminderMode = null;
        apiBaseInput = null;
        apiTokenInput = null;

        if (showingRecipeDetail) {
            buildRecipeDetail();
        } else if (tab == TAB_TODAY) {
            buildTodayTab();
        } else if (tab == TAB_USER) {
            buildMenuTab();
        } else if (tab == TAB_FRIDGE) {
            buildFridge();
        } else {
            buildSettingsTab();
            if (apiClient.isConfigured()) fetchStats();
        }

        if (!showingRecipeDetail) {
            buildNavigation();
        }
        contentScrollView.post(() -> contentScrollView.scrollTo(0, scroll));
    }

    private void resetTodayPushRecipes() {
        JSONObject state = readJsonPref(MenuState.TODAY);
        Recipe[] edited = MenuState.edited(state, todayDateKey());
        currentMealPlan = edited == null ? null : RecipeRepository.mealPlanById(state.optString("mealPlanId"));
        if (currentMealPlan == null) currentMealPlan = RecipeRepository.todayMealPlan();
        applyTodayRecipes(edited == null ? recipesForWeekOffset(0) : edited);
    }

    private void applyMealPlan(RecipeRepository.MealPlan mealPlan) {
        currentMealPlan = mealPlan;
        applyTodayRecipes(RecipeRepository.recipesForMealPlan(mealPlan));
    }

    private void applyTodayRecipes(Recipe[] recipes) {
        todayPushRecipes.clear();
        todayPushCategories.clear();
        for (int index = 0; index < recipes.length; index += 1) {
            Recipe recipe = recipes[index];

            if (recipe != null) {
                todayPushRecipes.add(recipe);
                todayPushCategories.add(RecipeRepository.mealCategoryForRecipe(recipe));
            }
        }

        currentRecipe = todayPushRecipes.isEmpty() ? RecipeRepository.todayRecipe() : todayPushRecipes.get(0);
    }

    private void saveTodayPushState() {
        JSONObject state = new JSONObject();
        JSONArray recipes = new JSONArray();

        try {
            state.put("date", todayDateKey());
            state.put("mealPlanId", currentMealPlan == null ? "" : currentMealPlan.id);

            for (int index = 0; index < todayPushRecipes.size(); index += 1) {
                Recipe recipe = todayPushRecipes.get(index);
                JSONObject item = new JSONObject();
                item.put("recipeId", recipe.id);
                item.put("category", categoryForTodayRow(index));
                recipes.put(item);
            }

            state.put("recipes", recipes);
            prefs.edit().putString(MenuState.TODAY, state.toString()).apply();
        } catch (Exception ignored) {
        }
    }

    private void showTodayPushList() {
        showingRecipeDetail = false;
        selectTab(TAB_TODAY);
    }

    private void showRecipeDetail(Recipe recipe) {
        detailReturnScroll = contentScrollView.getScrollY();
        currentRecipe = recipe;
        showingRecipeDetail = true;
        recipeDetailReturnTab = selectedTab;
        selectTab(selectedTab);
    }

    private void returnFromRecipeDetail() {
        showingRecipeDetail = false;
        selectTab(recipeDetailReturnTab, detailReturnScroll);
    }

    private boolean handleBackSwipe(MotionEvent event) {
        if (!showingRecipeDetail) {
            trackingBackSwipe = false;
            return false;
        }

        int action = event.getActionMasked();

        if (action == MotionEvent.ACTION_DOWN) {
            backSwipeStartX = event.getX();
            backSwipeStartY = event.getY();
            trackingBackSwipe = backSwipeStartX <= dp(36);
            return false;
        }

        if (!trackingBackSwipe) {
            return false;
        }

        if (action == MotionEvent.ACTION_UP) {
            boolean shouldReturn = isBackSwipe(event);
            trackingBackSwipe = false;

            if (shouldReturn) {
                returnFromRecipeDetail();
                return true;
            }

            return false;
        }

        if (action == MotionEvent.ACTION_CANCEL) {
            trackingBackSwipe = false;
        }

        return false;
    }

    private boolean isBackSwipe(MotionEvent event) {
        float distanceX = event.getX() - backSwipeStartX;
        float distanceY = Math.abs(event.getY() - backSwipeStartY);
        return distanceX >= dp(72) && distanceX > distanceY * 1.6f;
    }

    private void switchTodayMealPlan() {
        applyMealPlan(RecipeRepository.nextMealPlan(currentMealPlan));
        saveTodayPushState();
        toast("已换一组荤素汤搭配");
        showTodayPushList();
    }

    private void confirmDeleteTodayRecipe(Recipe recipe) {
        new AlertDialog.Builder(this)
                .setTitle("不做这道菜？")
                .setMessage("要把「" + recipe.name + "」从今天的推送里移除吗？"
                        + (todayCookedRecipeIds.contains(recipe.id) ? "\n做饭记录也将撤销，已扣食材会退回。" : ""))
                .setNegativeButton("取消", null)
                .setPositiveButton("删除", (dialog, which) -> deleteTodayRecipe(recipe))
                .show();
    }

    private void deleteTodayRecipe(Recipe recipe) {
        if (todayCookedRecipeIds.contains(recipe.id) && !canRestoreCooked(recipe)) return;
        for (int index = 0; index < todayPushRecipes.size(); index += 1) {
            if (todayPushRecipes.get(index).id.equals(recipe.id)) {
                todayPushRecipes.remove(index);
                if (index < todayPushCategories.size()) {
                    todayPushCategories.remove(index);
                }
                break;
            }
        }

        if (todayCookedRecipeIds.contains(recipe.id)) {
            unmarkCooked(recipe, false);
        }

        if (currentRecipe != null && currentRecipe.id.equals(recipe.id)) {
            currentRecipe = todayPushRecipes.isEmpty() ? RecipeRepository.todayRecipe() : todayPushRecipes.get(0);
        }

        saveTodayPushState();
        toast("已从今日推送移除");
        showTodayPushList();
    }

    private void replaceTodayRecipe(int recipeIndex) {
        if (recipeIndex < 0 || recipeIndex >= todayPushRecipes.size()) {
            return;
        }

        Recipe oldRecipe = todayPushRecipes.get(recipeIndex);
        String category = categoryForTodayRow(recipeIndex);
        Recipe newRecipe = RecipeRepository.nextRecipeInMealCategory(oldRecipe, category, todayRecipeIds());

        if (newRecipe == null || newRecipe.id.equals(oldRecipe.id)) {
            toast("没有可替换的" + category + "了");
            return;
        }

        todayPushRecipes.set(recipeIndex, newRecipe);

        if (currentRecipe != null && currentRecipe.id.equals(oldRecipe.id)) {
            currentRecipe = newRecipe;
        }

        saveTodayPushState();
        toast("已替换为 " + newRecipe.name);
        showTodayPushList();
    }

    private String[] todayRecipeIds() {
        String[] ids = new String[todayPushRecipes.size()];

        for (int index = 0; index < todayPushRecipes.size(); index += 1) {
            ids[index] = todayPushRecipes.get(index).id;
        }

        return ids;
    }

    private String categoryForTodayRow(int index) {
        if (index >= 0 && index < todayPushCategories.size()) {
            return todayPushCategories.get(index);
        }

        if (index >= 0 && index < todayPushRecipes.size()) {
            return RecipeRepository.mealCategoryForRecipe(todayPushRecipes.get(index));
        }

        return RecipeRepository.MEAL_CATEGORY_VEGETABLE;
    }

    private int mealCategoryColor(String category) {
        if (RecipeRepository.MEAL_CATEGORY_MEAT.equals(category)) {
            return Color.rgb(178, 72, 60);
        }

        if (RecipeRepository.MEAL_CATEGORY_SOUP.equals(category)) {
            return Color.rgb(58, 93, 124);
        }

        return Color.rgb(22, 122, 74);
    }

    private boolean containsTodayRecipe(String recipeId) {
        for (Recipe recipe : todayPushRecipes) {
            if (recipe.id.equals(recipeId)) {
                return true;
            }
        }

        return false;
    }

    private void buildTodayTab() {
        Calendar today = Calendar.getInstance(CHINA_TZ);
        LinearLayout brand = row();
        TextView logo = text("小饭谱", 18, true, GREEN);
        leadingIcon(logo, R.drawable.ic_chef_hat, 24, GREEN);
        brand.addView(logo, flex());
        String date = (today.get(Calendar.MONTH) + 1) + "月" + today.get(Calendar.DAY_OF_MONTH)
                + "日  " + WEEKDAY_LABELS[today.get(Calendar.DAY_OF_WEEK) - 1];
        brand.addView(text(date, 14, false, MUTED));
        contentRoot.addView(brand, space(14, 4));

        int cooked = 0;
        for (Recipe recipe : todayPushRecipes) {
            if (todayCookedRecipeIds.contains(recipe.id)) cooked++;
        }
        LinearLayout title = heading(contentRoot, "今日推送", 27, 10);
        if (cooked > 0 && getResources().getConfiguration().screenWidthDp >= 360) {
            TextView progress = text("已做 " + cooked + "/" + todayPushRecipes.size(), 13, true, GREEN);
            progress.setPadding(0, 0, dp(8), 0);
            title.addView(progress);
        }
        title.addView(command("换一组", R.drawable.ic_shuffle, GREEN, v -> switchTodayMealPlan()));
        if (todayPushRecipes.isEmpty()) {
            contentRoot.addView(text("今天还没有安排菜品", 15, false, MUTED), space(12, 14));
        }

        for (int i = 0; i < todayPushRecipes.size(); i++) {
            if (i != 0) divider(contentRoot);
            addTodayDish(i);
        }

        TextView add = text("加一道菜", 15, true, GREEN);
        leadingIcon(add, R.drawable.ic_plus, 18, GREEN);
        LinearLayout addLine = row();
        addLine.setGravity(Gravity.CENTER);
        addLine.setMinimumHeight(dp(46));
        addLine.setBackground(ripple(MINT, 8));
        addLine.setOnClickListener(v -> {
            selectedMenuCategory = "";
            menuSearchText = "";
            menuVisibleLimit = MENU_PAGE_SIZE;
            selectTab(TAB_USER);
        });
        addLine.addView(add);
        contentRoot.addView(addLine, space(6, 2));

        LinearLayout ingredients = heading(contentRoot, "我有的食材", 20, 17);
        ingredients.addView(command("管理冰箱", R.drawable.ic_refrigerator, GREEN, v -> openFridge(STOCK)));
        ingredientSummary = label("", 15, false);
        ingredientSummary.setGravity(Gravity.CENTER_VERTICAL);
        ingredientSummary.setMinHeight(dp(48));
        ingredientSummary.setPadding(dp(14), dp(10), dp(14), dp(10));
        ingredientSummary.setBackground(ripple(SURFACE, 8));
        ingredientSummary.setMaxLines(2);
        ingredientSummary.setEllipsize(android.text.TextUtils.TruncateAt.END);
        ingredientSummary.setOnClickListener(v -> openFridge(STOCK));
        contentRoot.addView(ingredientSummary);
        ingredientRecommendationRoot = column();
        contentRoot.addView(ingredientRecommendationRoot);
        renderIngredientRecommendations();
    }

    private void addTodayDish(int index) {
        Recipe recipe = todayPushRecipes.get(index);
        String category = categoryForTodayRow(index);
        boolean done = todayCookedRecipeIds.contains(recipe.id);
        boolean small = getResources().getConfiguration().screenWidthDp < 360;
        LinearLayout dish = row();
        dish.setBackground(ripple(Color.TRANSPARENT, 8));
        dish.setOnClickListener(v -> showRecipeDetail(recipe));
        dish.setPadding(0, dp(10), 0, dp(10));
        int side = small ? 76 : 96;
        FrameLayout photo = new FrameLayout(this);
        photo.addView(dishPhoto(recipe, side), new FrameLayout.LayoutParams(FULL, FULL));
        if (illustrative(recipe)) {
            TextView note = text("示意", 10, false, Color.WHITE);
            note.setPadding(dp(5), dp(1), dp(5), dp(1));
            note.setBackground(roundedRect(0x99000000, 4));
            FrameLayout.LayoutParams pos = new FrameLayout.LayoutParams(WRAP, WRAP, Gravity.START | Gravity.BOTTOM);
            pos.setMargins(dp(5), 0, 0, dp(5));
            photo.addView(note, pos);
        }
        dish.addView(photo, new LinearLayout.LayoutParams(dp(side), dp(side)));

        LinearLayout info = column();
        info.setPadding(dp(small ? 9 : 14), 0, 0, 0);
        TextView badge = text(category, 12, true, mealCategoryColor(category));
        badge.setBackground(roundedRect(categoryTint(category), 5));
        badge.setPadding(dp(7), dp(2), dp(7), dp(2));
        info.addView(badge, new LinearLayout.LayoutParams(WRAP, WRAP));
        TextView name = label(recipe.name, small ? 17 : 19, true);
        info.addView(name, space(6, 6));
        TextView meta = text(recipe.cookTime + " · " + recipe.difficulty, 13, false, MUTED);
        leadingIcon(meta, R.drawable.ic_clock, 14, MUTED);
        info.addView(meta);
        dish.addView(info, flex());

        LinearLayout tools = column();
        tools.setGravity(Gravity.END);
        ImageButton check = tool(done ? R.drawable.ic_check : R.drawable.ic_circle,
                (done ? "取消今天做了" : "今天做了") + recipe.name,
                done ? Color.WHITE : 0xff8eaaa0, v -> toggleCooked(recipe));
        check.setSelected(done);
        check.setPadding(dp(done ? 12 : 7), dp(done ? 12 : 7), dp(done ? 12 : 7), dp(done ? 12 : 7));
        if (done) {
            check.setBackground(new android.graphics.drawable.InsetDrawable(oval(GREEN, GREEN, 0), dp(8)));
        }
        tools.addView(check);
        LinearLayout edit = row();
        edit.addView(tool(R.drawable.ic_refresh_cw, "替换" + recipe.name, MUTED, v -> replaceTodayRecipe(index)));
        edit.addView(tool(R.drawable.ic_trash_2, "删除" + recipe.name, MUTED, v -> confirmDeleteTodayRecipe(recipe)));
        tools.addView(edit, space(6, 0));
        dish.addView(tools, new LinearLayout.LayoutParams(dp(84), WRAP));
        contentRoot.addView(dish);
    }

    private int categoryTint(String category) {
        if (RecipeRepository.MEAL_CATEGORY_MEAT.equals(category)) return 0xffffeee7;
        if (RecipeRepository.MEAL_CATEGORY_SOUP.equals(category)) return 0xffeaf2fc;
        return MINT;
    }

    private void renderIngredientRecommendations() {
        if (ingredientRecommendationRoot == null) return;
        ingredientRecommendationRoot.removeAllViews();
        String names = pantry.names();
        ingredientSummary.setText(names.isEmpty() ? "添加家里的食材" : names);
        ingredientSummary.setTextColor(names.isEmpty() ? MUTED : INK);
        leadingIcon(ingredientSummary, R.drawable.ic_carrot, 20, GREEN);
        if (!names.isEmpty()) renderDailyBalancedRecommendations();
        renderWeeklyBalancedPlan();
        LinearLayout shopping = heading(ingredientRecommendationRoot, "下周采购", 20, 16);
        shopping.addView(command("采购清单", R.drawable.ic_shopping_basket, GREEN, v -> openFridge(SHOPPING)));
        ingredientRecommendationRoot.addView(text(nextShoppingWeekRangeText() + "  ·  周日 12:00 提醒", 14, false, MUTED));
    }

    private List<Pantry.Match> rankedMatches() {
        return pantry.ranked(RecipeRepository.FALLBACK_RECIPES, dateKeyForOffset(2));
    }

    private List<Pantry.Match> availableFor(String category, List<Pantry.Match> ranked) {
        List<Pantry.Match> list = new ArrayList<>();
        for (Pantry.Match match : ranked) {
            if (match.missing.isEmpty() && category.equals(RecipeRepository.mealCategoryForRecipe(match.recipe))) {
                list.add(match);
            }
        }
        return list;
    }

    private void renderDailyBalancedRecommendations() {
        LinearLayout h = heading(ingredientRecommendationRoot, "今日均衡推荐", 19, 12);
        h.addView(command("能做什么", R.drawable.ic_chef_hat, GREEN, v -> openFridge(MATCHES)));
        LinearLayout grid = row();
        List<Pantry.Match> ranked = rankedMatches();
        grid.setGravity(Gravity.TOP);
        for (int i = 0; i < BALANCED_CATEGORIES.length; i++) {
            String category = BALANCED_CATEGORIES[i];
            List<Pantry.Match> list = availableFor(category, ranked);
            if (list.isEmpty()) {
                TextView empty = text(category + "\n暂无匹配", 13, false, MUTED);
                empty.setGravity(Gravity.CENTER);
                empty.setMinimumHeight(dp(82));
                empty.setBackground(ripple(SURFACE, 8));
                empty.setOnClickListener(v -> openFridge(MATCHES));
                LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, FULL, 1);
                params.leftMargin = i == 0 ? 0 : dp(8);
                grid.addView(empty, params);
                continue;
            }
            Pantry.Match selected = list.get(0);
            for (Pantry.Match m : list) {
                if (m.recipe.id.equals(balancedRecommendationOverrides.get(category))) selected = m;
            }
            addBalancedRecommendationTile(grid, selected, category, i);
        }
        ingredientRecommendationRoot.addView(grid);
    }

    private void addBalancedRecommendationTile(LinearLayout grid, Pantry.Match match, String category, int index) {
        Recipe recipe = match.recipe;
        boolean expanded = recipe.id.equals(expandedBalancedRecommendationId);
        int categoryColor = mealCategoryColor(category);
        LinearLayout tile = column();
        tile.setGravity(Gravity.CENTER);
        tile.setPadding(dp(3), dp(8), dp(3), dp(8));
        tile.setMinimumHeight(dp(82));
        tile.setBackground(ripple(categoryTint(category), 8));
        tile.setOnClickListener(v -> {
            expandedBalancedRecommendationId = expanded ? "" : recipe.id;
            renderIngredientRecommendations();
        });
        TextView type = text(category, 12, true, categoryColor);
        type.setGravity(Gravity.CENTER);
        tile.addView(type);
        TextView name = label(recipe.name, 14, true);
        name.setGravity(Gravity.CENTER);
        tile.addView(name, space(5, 0));

        if (!match.unmeasured.isEmpty()) {
            TextView note = text("待核量", 11, false, categoryColor);
            note.setGravity(Gravity.CENTER);
            tile.addView(note);
        }
        if (expanded) {
            LinearLayout actions = row();
            actions.addView(tool(R.drawable.ic_plus, "加入今日推送 " + recipe.name, GREEN,
                    v -> addRecommendationToToday(recipe, category)), new LinearLayout.LayoutParams(0, dp(42), 1));
            actions.addView(tool(R.drawable.ic_refresh_cw, "换一道" + category, categoryColor,
                    v -> replaceBalancedRecommendation(recipe, category)), new LinearLayout.LayoutParams(0, dp(42), 1));
            tile.addView(actions, space(4, 0));
        }
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, FULL, 1);
        params.leftMargin = index == 0 ? 0 : dp(8);
        grid.addView(tile, params);
    }

    private void addRecommendationToToday(Recipe recipe, String category) {
        if (containsTodayRecipe(recipe.id)) {
            toast("今日推送里已经有 " + recipe.name);
            return;
        }

        boolean wasEmpty = todayPushRecipes.isEmpty();
        todayPushRecipes.add(recipe);
        todayPushCategories.add(category);

        if (wasEmpty) {
            currentRecipe = recipe;
        }

        saveTodayPushState();
        expandedBalancedRecommendationId = "";
        toast("已加到今日推送：" + recipe.name);
        showTodayPushList();
    }

    private void replaceBalancedRecommendation(Recipe recipe, String category) {
        Recipe newRecipe = nextMatchedRecommendationRecipe(recipe, category);

        if (newRecipe == null || newRecipe.id.equals(recipe.id)) {
            toast("没有更多符合现有食材的" + category + "了");
            return;
        }

        balancedRecommendationOverrides.put(category, newRecipe.id);
        expandedBalancedRecommendationId = newRecipe.id;
        toast("已换成 " + newRecipe.name);
        renderIngredientRecommendations();
    }

    private Recipe nextMatchedRecommendationRecipe(Recipe current, String category) {
        List<Pantry.Match> list = availableFor(category, rankedMatches());
        int start = -1;
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).recipe.id.equals(current.id)) start = i;
        }
        for (int step = 1; step <= list.size(); step++) {
            Recipe next = list.get((start + step) % list.size()).recipe;
            if (!next.id.equals(current.id) && !containsTodayRecipe(next.id)) return next;
        }
        return null;
    }

    private void renderWeeklyBalancedPlan() {
        LinearLayout title = heading(ingredientRecommendationRoot, "一周计划", 20, 17);
        title.addView(command("换这天", R.drawable.ic_refresh_cw, GREEN, v -> replaceWeekPlanDay(planDay)));
        LinearLayout days = row();
        Calendar date = Calendar.getInstance(CHINA_TZ);
        for (int i = 0; i < 7; i++) {
            int offset = i;
            boolean active = planDay == i;
            LinearLayout day = column();
            day.setGravity(Gravity.CENTER);
            day.setPadding(0, dp(8), 0, dp(8));
            day.setBackground(ripple(active ? GREEN : Color.TRANSPARENT, 8));
            day.setSelected(active);
            day.setOnClickListener(v -> {
                planDay = offset;
                renderIngredientRecommendations();
            });
            String weekday = i == 0 ? "今天" : WEEKDAY_LABELS[date.get(Calendar.DAY_OF_WEEK) - 1];
            day.addView(text(weekday, 12, false, active ? Color.WHITE : MUTED), new LinearLayout.LayoutParams(WRAP, WRAP));
            TextView num = text(String.valueOf(date.get(Calendar.DAY_OF_MONTH)), 17, true, active ? Color.WHITE : INK);
            num.setGravity(Gravity.CENTER);
            day.addView(num, space(4, 0));
            day.setContentDescription(weekLabel(i) + " " + (date.get(Calendar.MONTH) + 1) + "月" + num.getText() + "日");
            days.addView(day, flex());
            date.add(Calendar.DAY_OF_YEAR, 1);
        }
        ingredientRecommendationRoot.addView(days, space(0, 8));
        Recipe[] recipes = planDay == 0 ? todayPushRecipes.toArray(new Recipe[0]) : recipesForWeekOffset(planDay);
        for (int i = 0; i < recipes.length; i++) {
            Recipe recipe = recipes[i];
            LinearLayout line = row();
            line.setMinimumHeight(dp(54));
            line.setOnClickListener(v -> showRecipeDetail(recipe));
            line.setBackground(ripple(Color.TRANSPARENT, 8));
            line.addView(dishPhoto(recipe, 40), new LinearLayout.LayoutParams(dp(44), dp(40)));
            String category = RecipeRepository.mealCategoryForRecipe(recipe);
            TextView type = text(category, 13, true, mealCategoryColor(category));
            type.setPadding(dp(12), 0, dp(10), 0);
            line.addView(type);
            line.addView(label(recipe.name, 15, true), flex());
            line.addView(text(recipe.cookTime, 13, false, MUTED));
            ingredientRecommendationRoot.addView(line);
        }
        int missing = 0;
        int check = 0;
        for (Pantry.Amount a : Pantry.requirements(Arrays.asList(recipes))) {
            int gap = pantry.shortfall(a);
            if (gap > 0) missing++;
            if (gap < 0) check++;
        }
        String report = recipes.length == 0 ? "还没有安排菜品" : missing == 0 ? "主料已列入库存" : "还缺 " + missing + " 种主料";
        if (check > 0) report += "  ·  " + check + " 种待核量";
        ingredientRecommendationRoot.addView(text(report, 13, false, MUTED), space(6, 0));
    }

    private void openFridge(int page) {
        fridgePage = page;
        selectTab(TAB_FRIDGE);
    }

    private void buildFridge() {
        LinearLayout title = heading(contentRoot, "冰箱", 27, 12);
        if (fridgePage == SHOPPING) {
            title.addView(command("分享", R.drawable.ic_share_2, GREEN, v -> shareShopping()));
        } else {
            title.addView(command("加食材", R.drawable.ic_plus, GREEN, v -> editStock(null)));
        }
        segments(new String[]{"库存", "能做什么", "下周采购"}, fridgePage, this::openFridge);
        if (fridgePage == STOCK) buildStock();
        else if (fridgePage == MATCHES) buildMatches();
        else buildShopping();
    }

    private void segments(String[] labels, int current, java.util.function.IntConsumer select) {
        contentRoot.addView(segmentControl(labels, current, select, SURFACE), space(10, 8));
    }

    private LinearLayout segmentControl(String[] labels, int current, java.util.function.IntConsumer select, int color) {
        LinearLayout wrap = row();
        wrap.setBackground(roundedRect(color, 8));
        wrap.setPadding(dp(3), dp(3), dp(3), dp(3));
        for (int i = 0; i < labels.length; i++) {
            int index = i;
            boolean selected = current == i;
            TextView option = text(labels[i], 14, selected, selected ? Color.WHITE : MUTED);
            option.setGravity(Gravity.CENTER);
            option.setMinHeight(dp(42));
            option.setSelected(selected);
            option.setBackground(ripple(selected ? GREEN : Color.TRANSPARENT, 6));
            option.setOnClickListener(v -> select.accept(index));
            wrap.addView(option, flex());
        }
        return wrap;
    }

    private void buildStock() {
        List<Pantry.Amount> items = pantry.sorted();
        int soon = 0;
        int unknown = 0;
        String cutoff = dateKeyForOffset(2);
        for (Pantry.Amount a : items) {
            if (a.urgent(cutoff)) soon++;
            if (a.quantity == 0) unknown++;
        }
        LinearLayout metrics = row();
        metrics.setBackground(roundedRect(MINT, 8));
        metrics.setPadding(0, dp(14), 0, dp(14));
        addMetric(metrics, items.size(), "食材种类");
        addMetric(metrics, soon, "优先检查");
        addMetric(metrics, unknown, "待核量");
        contentRoot.addView(metrics, space(9, 4));
        LinearLayout title = heading(contentRoot, "我的食材", 19, 12);
        title.addView(command("批量录入", R.drawable.ic_pen_line, GREEN, v -> bulkStock()));
        if (items.isEmpty()) {
            TextView empty = text("冰箱里还没有食材", 16, false, MUTED);
            empty.setGravity(Gravity.CENTER);
            contentRoot.addView(empty, space(42, 18));
            Button first = button("添加第一种食材");
            first.setOnClickListener(v -> editStock(null));
            contentRoot.addView(first, new LinearLayout.LayoutParams(FULL, dp(48)));
        }
        for (Pantry.Amount a : items) {
            LinearLayout line = row();
            line.setMinimumHeight(dp(65));
            line.setBackground(ripple(Color.TRANSPARENT, 8));
            line.setOnClickListener(v -> editStock(a));
            LinearLayout info = column();
            info.addView(label(a.name, 16, true));
            String hint = a.bought.isEmpty() ? "" : a.bought.substring(5).replace('-', '/') + " 入库";
            if (!a.useBy.isEmpty()) {
                if (!hint.isEmpty()) hint += "  ·  ";
                hint += a.useBy.substring(5).replace('-', '/') +
                        (a.useBy.compareTo(todayDateKey()) < 0 ? " 已过提醒日" : " 提醒");
            }
            if (!hint.isEmpty()) info.addView(text(hint, 12, false, a.urgent(cutoff) ? 0xff9b501f : MUTED), space(4, 0));
            line.addView(info, flex());
            line.addView(text(a.display(), 15, true, a.quantity == 0 ? 0xff9b501f : GREEN));
            line.addView(tool(R.drawable.ic_trash_2, "移除" + a.name, MUTED, v ->
                    new AlertDialog.Builder(this).setTitle("移除「" + a.name + "」？")
                            .setNegativeButton("取消", null).setPositiveButton("移除", (d, w) -> {
                                pantry.remove(a.name);
                                changedStock();
                            }).show()));
            contentRoot.addView(line);
            divider(contentRoot);
        }
    }

    private void changedStock() {
        saveStock(prefs.edit()).apply();
        selectTab(TAB_FRIDGE, contentScrollView.getScrollY());
    }

    private LinearLayout dialogPanel() {
        LinearLayout panel = column();
        panel.setPadding(dp(22), dp(10), dp(22), 0);
        return panel;
    }

    private void bulkStock() {
        LinearLayout panel = dialogPanel();
        EditText field = input("鸡蛋6个、番茄2个、猪肉500克");
        field.setSingleLine(false);
        field.setMinLines(3);
        field.setGravity(Gravity.TOP | Gravity.START);
        field.setPadding(dp(10), dp(12), dp(10), dp(12));
        panel.addView(field, new LinearLayout.LayoutParams(FULL, WRAP));
        TextView error = text("", 13, false, 0xffad3826);
        panel.addView(error);
        AlertDialog dialog = new AlertDialog.Builder(this).setTitle("批量更新库存余量")
                .setView(panel).setNegativeButton("取消", null).setPositiveButton("更新余量", null).show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            try {
                Map<String, Pantry.Amount> updates = new LinkedHashMap<>();
                for (String row : Pantry.splitEntries(field.getText().toString())) {
                    if (row.isEmpty()) continue;
                    Pantry.Amount a = pantry.parse(row);
                    Pantry.Amount old = pantry.get(a.name);
                    if (old != null && a.quantity == 0) continue;
                    if (updates.containsKey(a.name)) throw new IllegalArgumentException(a.name + " 重复了");
                    updates.put(a.name, new Pantry.Amount(a.name, a.quantity, a.unit,
                            old == null ? todayDateKey() : old.bought, old == null ? "" : old.useBy));
                }
                if (updates.isEmpty()) throw new IllegalArgumentException("没有新的食材或数量");
                for (Pantry.Amount a : updates.values()) pantry.put(a);
                dialog.dismiss();
                changedStock();
            } catch (IllegalArgumentException e) {
                error.setText(e.getMessage());
            }
        });
    }

    private TextView dateField(LinearLayout panel, String title, String initial, boolean optional) {
        LinearLayout line = row();
        line.setMinimumHeight(dp(48));
        line.addView(label(title, 15, false), flex());
        TextView value = text(initial.isEmpty() ? "未设置" : initial, 14, false, GREEN);
        value.setTag(initial);
        leadingIcon(value, R.drawable.ic_calendar_days, 16, GREEN);
        line.addView(value);
        line.setBackground(ripple(Color.TRANSPARENT, 8));
        line.setOnClickListener(v -> {
            String s = value.getTag().toString();
            if (s.isEmpty()) s = optional ? dateKeyForOffset(3) : todayDateKey();
            java.time.LocalDate date = java.time.LocalDate.parse(s);
            DatePickerDialog picker = new DatePickerDialog(this, (p, y, m, d) -> {
                String updated = java.time.LocalDate.of(y, m + 1, d).toString();
                value.setText(updated);
                value.setTag(updated);
            }, date.getYear(), date.getMonthValue() - 1, date.getDayOfMonth());
            if (optional) picker.setButton(AlertDialog.BUTTON_NEUTRAL, "清除", (d, w) -> {
                value.setText("未设置");
                value.setTag("");
            });
            else picker.getDatePicker().setMaxDate(System.currentTimeMillis());
            picker.show();
        });
        panel.addView(line);
        return value;
    }

    private void editStock(Pantry.Amount item) {
        LinearLayout panel = dialogPanel();
        AutoCompleteTextView name = new AutoCompleteTextView(this);
        name.setTextSize(16);
        name.setTextColor(INK);
        name.setHint("食材名称");
        name.setHintTextColor(MUTED);
        name.setThreshold(1);
        name.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_dropdown_item_1line,
                new ArrayList<>(pantry.knownNames())));
        name.setBackground(roundedRect(SURFACE, 8));
        name.setPadding(dp(12), 0, dp(12), 0);
        panel.addView(name, new LinearLayout.LayoutParams(FULL, dp(50)));
        EditText quantity = input("余量（可不填）");
        quantity.setInputType(InputType.TYPE_CLASS_NUMBER);
        LinearLayout qtyLine = row();
        qtyLine.addView(quantity, new LinearLayout.LayoutParams(0, dp(50), 1));
        Spinner unit = new Spinner(this);
        List<String> units = Arrays.asList("克", "个", "根", "条", "颗", "毫升", "袋", "盒", "瓶", "把", "只");
        unit.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, units));
        qtyLine.addView(unit, new LinearLayout.LayoutParams(dp(104), dp(50)));
        panel.addView(qtyLine, space(10, 6));
        if (item != null) {
            name.setText(item.name, false);
            name.setEnabled(false);
            if (item.quantity > 0) quantity.setText(String.valueOf(item.quantity));
            unit.setSelection(Math.max(0, units.indexOf(item.unit)));
        } else {
            name.addTextChangedListener(new TextWatcher() {
                @Override public void beforeTextChanged(CharSequence s, int st, int n, int a) {}
                @Override public void onTextChanged(CharSequence s, int st, int b, int n) {}
                @Override public void afterTextChanged(Editable s) {
                    unit.setSelection(Math.max(0, units.indexOf(pantry.unit(s.toString()))));
                }
            });
        }
        TextView bought = dateField(panel, "购入日期", item == null ? todayDateKey() : item.bought, false);
        TextView useBy = dateField(panel, "优先使用日", item == null ? "" : item.useBy, true);
        TextView error = text("", 13, false, 0xffad3826);
        panel.addView(error);
        ScrollView scroll = new ScrollView(this);
        scroll.addView(panel);
        AlertDialog dialog = new AlertDialog.Builder(this).setTitle(item == null ? "添加食材" : "编辑余量")
                .setView(scroll).setNegativeButton("取消", null).setPositiveButton("保存", null).show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            try {
                String raw = name.getText().toString().trim();
                if (raw.isEmpty()) throw new IllegalArgumentException("请填写食材名称");
                String key = item == null ? pantry.parse(raw).name : item.name;
                if (item == null && raw.matches(".*[0-9].*")) throw new IllegalArgumentException("请在余量栏填写数量");
                if (item == null && pantry.get(key) != null) throw new IllegalArgumentException("已有" + key + "，请到库存中编辑余量");
                String q = quantity.getText().toString();
                if (q.length() > 7 || (!q.isEmpty() && Integer.parseInt(q) <= 0)) {
                    throw new IllegalArgumentException("请填正整数，或留空待核量");
                }
                String start = bought.getTag().toString(), end = useBy.getTag().toString();
                if (!end.isEmpty() && end.compareTo(start) < 0) throw new IllegalArgumentException("优先使用日不能早于购入日");
                pantry.put(new Pantry.Amount(key, q.isEmpty() ? 0 : Integer.parseInt(q),
                        unit.getSelectedItem().toString(), start, end));
                dialog.dismiss();
                changedStock();
            } catch (IllegalArgumentException e) {
                error.setText(e.getMessage());
            }
        });
    }

    private void buildMatches() {
        List<Pantry.Match> all = rankedMatches();
        int[] counts = new int[3];
        for (Pantry.Match match : all) counts[Math.min(2, match.missing.size())]++;
        segments(new String[]{"主料有 " + counts[0], "缺一种 " + counts[1], "缺多种 " + counts[2]},
                foodFilter, i -> { foodFilter = i; openFridge(MATCHES); });
        if (counts[foodFilter] == 0) {
            TextView empty = text("暂无符合条件的菜谱", 15, false, MUTED);
            empty.setGravity(Gravity.CENTER);
            contentRoot.addView(empty, space(46, 0));
        }
        for (Pantry.Match match : all) {
            if (Math.min(2, match.missing.size()) != foodFilter) continue;
            Recipe recipe = match.recipe;
            LinearLayout line = row();
            line.setBackground(ripple(Color.TRANSPARENT, 8));
            line.setPadding(0, dp(10), 0, dp(10));
            line.setOnClickListener(v -> showRecipeDetail(recipe));
            if (!illustrative(recipe)) {
                line.addView(dishPhoto(recipe, 58), new LinearLayout.LayoutParams(dp(62), dp(58)));
            }
            LinearLayout info = column();
            if (line.getChildCount() > 0) info.setPadding(dp(12), 0, 0, 0);
            info.addView(label(recipe.name, 16, true));
            String state = match.status();
            if (match.priority > 0 && match.missing.isEmpty()) state = "优先使用  ·  " + state;
            info.addView(text(state, 13, false, match.missing.isEmpty() && match.unmeasured.isEmpty()
                    ? GREEN : MUTED), space(4, 0));
            line.addView(info, flex());
            line.addView(menuAddButton(recipe, MINT));
            contentRoot.addView(line);
            divider(contentRoot);
        }
    }

    private List<Pantry.Amount> nextWeekNeeds() {
        List<Recipe> plan = new ArrayList<>();
        int start = nextShoppingWeekStartOffset();
        JSONObject week = readWeekPlanOverrides();
        for (int i = start; i < start + 7; i++) {
            Collections.addAll(plan, MenuState.forDay(week, dateKeyForOffset(i), i));
        }
        return Pantry.requirements(plan);
    }

    private JSONObject shoppingReceipt() {
        JSONObject receipt = readJsonPref(KEY_BOUGHT);
        String start = dateKeyForOffset(nextShoppingWeekStartOffset());
        if (start.equals(receipt.optString("week"))) return receipt;
        try {
            return new JSONObject().put("week", start);
        } catch (org.json.JSONException e) {
            throw new IllegalStateException(e);
        }
    }

    private void buildShopping() {
        List<Pantry.Amount> needs = nextWeekNeeds();
        JSONObject receipt = shoppingReceipt();
        int left = 0;
        int check = 0;
        for (Pantry.Amount a : needs) {
            int gap = pantry.shortfall(a);
            if (gap > 0) left++;
            if (gap < 0) check++;
        }
        LinearLayout summary = column();
        summary.setBackground(roundedRect(MINT, 8));
        summary.setPadding(dp(14), dp(14), dp(14), dp(14));
        summary.addView(text(nextShoppingWeekRangeText() + "  ·  2 人份", 14, false, GREEN));
        summary.addView(label("待采购 " + left + " 种  ·  待核量 " + check + " 种", 19, true), space(7, 0));
        contentRoot.addView(summary, space(8, 6));
        LinearLayout plan = heading(contentRoot, "下周菜单", 18, 4);
        plan.addView(command("查看", R.drawable.ic_calendar_days, GREEN, v -> showNextWeek()));
        if (left == 0 && check == 0) {
            contentRoot.addView(text("下周主料已备齐", 16, true, GREEN), space(10, 10));
        }
        String[] groups = {"肉禽水产", "蔬菜菌菇", "蛋奶豆制品及其他", "待核量"};
        for (int group = 0; group < groups.length; group++) {
            boolean first = true;
            for (Pantry.Amount a : needs) {
                int gap = pantry.shortfall(a);
                if (gap == 0 || group != (gap < 0 ? 3 : Pantry.group(a.name))) continue;
                if (first) {
                    contentRoot.addView(sectionTitle(groups[group]));
                    first = false;
                }
                LinearLayout line = row();
                line.setMinimumHeight(dp(60));
                line.setBackground(ripple(Color.TRANSPARENT, 8));
                View.OnClickListener action = v -> {
                    if (gap < 0) editStock(pantry.get(a.name));
                    else confirmPurchase(a, gap);
                };
                line.setOnClickListener(action);
                line.addView(tool(gap < 0 ? R.drawable.ic_pen_line : R.drawable.ic_circle,
                        (gap < 0 ? "核对" : "买到并入库") + a.name,
                        gap > 0 ? MUTED : GREEN, action));
                LinearLayout info = column();
                info.addView(label(a.name, 16, true));
                Pantry.Amount stored = pantry.get(a.name);
                String note = "需 " + a.display() + "  ·  现有 " + (stored == null ? "0" : stored.display());
                info.addView(text(note, 12, false, MUTED), space(3, 0));
                line.addView(info, flex());
                line.addView(text(gap < 0 ? "核对" : gap + " " + a.unit, 14, true, GREEN));
                contentRoot.addView(line);
                divider(contentRoot);
            }
        }
        boolean firstReceipt = true;
        for (String name : pantry.knownNames()) {
            int bought = receipt.optInt(name);
            if (bought <= 0) continue;
            if (firstReceipt) contentRoot.addView(sectionTitle("本周已入库"));
            firstReceipt = false;
            Pantry.Amount a = new Pantry.Amount(name, bought, pantry.unit(name));
            LinearLayout line = row();
            line.setMinimumHeight(dp(54));
            line.setBackground(ripple(Color.TRANSPARENT, 8));
            line.setOnClickListener(v -> confirmPurchase(a, -bought));
            line.addView(tool(R.drawable.ic_check, "撤销入库" + name, GREEN, v -> confirmPurchase(a, -bought)));
            line.addView(label(name, 16, true), flex());
            line.addView(text(a.display(), 14, true, GREEN));
            contentRoot.addView(line);
            divider(contentRoot);
        }
    }

    private void confirmPurchase(Pantry.Amount need, int delta) {
        boolean add = delta > 0;
        new AlertDialog.Builder(this).setTitle(add ? "买到了，加入冰箱？" : "撤销这笔入库？")
                .setMessage(need.name + "  " + Math.abs(delta) + " " + need.unit)
                .setNegativeButton("取消", null)
                .setPositiveButton(add ? "确认入库" : "撤销入库", (d, w) -> {
                    JSONObject receipt = shoppingReceipt();
                    try {
                        int count = receipt.optInt(need.name) + delta;
                        if (count < 0) return;
                        receipt.put(need.name, count);
                        Pantry.Amount item = new Pantry.Amount(need.name, Math.abs(delta), need.unit, todayDateKey(), "");
                        if (add) pantry.restore(Collections.singletonList(item));
                        else pantry.deduct(Collections.singletonList(item));
                        saveStock(prefs.edit().putString(KEY_BOUGHT, receipt.toString())).apply();
                        selectTab(TAB_FRIDGE, contentScrollView.getScrollY());
                        toast(add ? "已加入冰箱" : "已撤销入库");
                    } catch (IllegalArgumentException | org.json.JSONException e) {
                        toast("库存有变动，请先核对余量");
                    }
                }).show();
    }

    private void showNextWeek() {
        int start = nextShoppingWeekStartOffset();
        String[] preview = new String[7];
        for (int i = 0; i < 7; i++) {
            Recipe[] day = recipesForWeekOffset(start + i);
            preview[i] = weekLabel(start + i) + "   " + dateKeyForOffset(start + i).substring(5)
                    + "\n" + day[0].name + "、" + day[1].name + "、" + day[2].name;
        }
        new AlertDialog.Builder(this).setTitle("下周菜单").setItems(preview, (d, index) -> {
            int offset = start + index;
            new AlertDialog.Builder(this).setTitle("更换" + weekLabel(offset) + "的搭配？")
                    .setMessage(preview[index]).setNegativeButton("取消", null)
                    .setPositiveButton("换一组", (dialog, which) -> {
                        replaceWeekPlanDay(offset);
                        openFridge(SHOPPING);
                    }).show();
        }).setNegativeButton("关闭", null).show();
    }

    private void shareShopping() {
        StringBuilder list = new StringBuilder("小饭谱 · 下周采购 ").append(nextShoppingWeekRangeText()).append("\n");
        for (Pantry.Amount item : nextWeekNeeds()) {
            int gap = pantry.shortfall(item);
            if (gap == 0) continue;
            list.append(item.name).append("  ").append(gap < 0 ? "待核量，需 " + item.display() : gap + item.unit).append("\n");
        }
        Intent send = new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, list.toString());
        startActivity(Intent.createChooser(send, "分享下周采购清单"));
    }

    private int nextShoppingWeekStartOffset() {
        Calendar calendar = Calendar.getInstance(CHINA_TZ);
        return Pantry.nextMonday(calendar.get(Calendar.DAY_OF_WEEK));
    }

    private String nextShoppingWeekRangeText() {
        int startOffset = nextShoppingWeekStartOffset();
        return dateKeyForOffset(startOffset).substring(5).replace('-', '/') + " 至 "
                + dateKeyForOffset(startOffset + 6).substring(5).replace('-', '/');
    }

    private Recipe[] recipesForWeekOffset(int offset) {
        return MenuState.forDay(readWeekPlanOverrides(), dateKeyForOffset(offset), offset);
    }

    private void replaceWeekPlanDay(int offset) {
        int shift = nextWeekPlanShift(offset);
        Recipe[] recipes = RecipeRepository.recipesForMealPlan(RecipeRepository.mealPlanForDayOffset(offset + shift));
        saveWeekPlanRecipes(offset, recipes);
        if (offset == 0) {
            applyTodayRecipes(recipes);
            saveTodayPushState();
            selectTab(TAB_TODAY, contentScrollView.getScrollY());
        } else {
            renderIngredientRecommendations();
        }
        toast("已换 " + weekLabel(offset) + " 的搭配");
    }

    private int nextWeekPlanShift(int offset) {
        String dateKey = dateKeyForOffset(offset);
        JSONObject shifts = readJsonPref(KEY_WEEK_PLAN_SHIFTS);
        int nextShift = shifts.optInt(dateKey, 0) + 1;

        try {
            shifts.put(dateKey, nextShift);
        } catch (Exception ignored) {
        }

        prefs.edit().putString(KEY_WEEK_PLAN_SHIFTS, shifts.toString()).apply();
        return nextShift;
    }

    private void saveWeekPlanRecipes(int offset, Recipe[] recipes) {
        JSONObject allOverrides = readWeekPlanOverrides();
        JSONObject dayOverride = new JSONObject();

        try {
            for (int slot = 0; slot < recipes.length; slot++) {
                dayOverride.put(MenuState.SLOTS[slot], recipes[slot].id);
            }
            allOverrides.put(dateKeyForOffset(offset), dayOverride);
        } catch (Exception ignored) {
        }

        prefs.edit().putString(MenuState.WEEK, allOverrides.toString()).apply();
    }

    private void showArrangeRecipeDialog(Recipe recipe) {
        if (recipe == null) {
            return;
        }

        String[] names = new String[nextShoppingWeekStartOffset() + 7];
        for (int offset = 0; offset < names.length; offset++) {
            names[offset] = dateKeyForOffset(offset).substring(5).replace('-', '/') + "    " + weekLabel(offset);
        }
        new AlertDialog.Builder(this)
                .setTitle("安排「" + recipe.name + "」")
                .setItems(names, (dialog, offset) -> arrangeRecipeToWeekDay(recipe, offset))
                .setNegativeButton("取消", null)
                .show();
    }

    private void arrangeRecipeToWeekDay(Recipe recipe, int offset) {
        Recipe[] recipes = recipesForWeekOffset(offset);
        String category = RecipeRepository.mealCategoryForRecipe(recipe);

        if (RecipeRepository.MEAL_CATEGORY_MEAT.equals(category)) {
            recipes[0] = recipe;
        } else if (RecipeRepository.MEAL_CATEGORY_SOUP.equals(category)) {
            recipes[2] = recipe;
        } else {
            recipes[1] = recipe;
        }

        saveWeekPlanRecipes(offset, recipes);
        if (offset == 0 && !containsTodayRecipe(recipe.id)) {
            int pos = todayPushCategories.indexOf(category);
            if (pos < 0) {
                todayPushRecipes.add(recipe);
                todayPushCategories.add(category);
            } else {
                todayPushRecipes.set(pos, recipe);
            }
            saveTodayPushState();
        }
        planDay = offset < 7 ? offset : 0;
        toast("已安排到 " + weekLabel(offset));
    }

    private JSONObject readWeekPlanOverrides() {
        return readJsonPref(MenuState.WEEK);
    }

    private JSONObject readJsonPref(String key) {
        return MenuState.read(prefs.getString(key, "{}"));
    }

    private String weekLabel(int offset) {
        Calendar calendar = Calendar.getInstance(CHINA_TZ);
        calendar.add(Calendar.DAY_OF_YEAR, offset);
        String weekday = WEEKDAY_LABELS[calendar.get(Calendar.DAY_OF_WEEK) - 1];

        if (offset == 0) {
            return "今天 · " + weekday;
        }

        if (offset == 1) {
            return "明天 · " + weekday;
        }

        return weekday;
    }

    private void buildRecipeDetail() {
        Recipe recipe = currentRecipe;
        LinearLayout toolbar = row();
        toolbar.addView(tool(R.drawable.ic_arrow_left, "返回", INK, v -> returnFromRecipeDetail()));
        toolbar.addView(label("菜谱详情", 17, true), flex());
        boolean starred = favorites.contains(recipe.id);
        ImageButton star = tool(R.drawable.ic_heart, starred ? "取消收藏" : "收藏",
                starred ? 0xffc34c3a : MUTED, v -> {
                    if (!favorites.add(recipe.id)) favorites.remove(recipe.id);
                    prefs.edit().putStringSet(KEY_FAVORITES, new HashSet<>(favorites)).apply();
                    toast(favorites.contains(recipe.id) ? "已收藏" : "已取消收藏");
                    selectTab(selectedTab, contentScrollView.getScrollY());
                });
        if (starred) star.setBackground(oval(0xffffeee9, Color.TRANSPARENT, 0));
        star.setSelected(starred);
        toolbar.addView(star);
        if (!containsTodayRecipe(recipe.id)) {
            toolbar.addView(command("加入今日", R.drawable.ic_plus, GREEN,
                    v -> addRecommendationToToday(recipe, RecipeRepository.mealCategoryForRecipe(recipe))));
        } else {
            toolbar.addView(text("今日菜单", 14, true, GREEN));
        }
        contentRoot.addView(toolbar, space(4, 10));

        int height = Math.min(300, (getResources().getConfiguration().screenWidthDp - 36) * 2 / 3);
        ImageView photo = photoView();
        FrameLayout cover = new FrameLayout(this);
        cover.addView(photo, new FrameLayout.LayoutParams(FULL, FULL));
        if (RecipeRepository.getRecipeById(recipe.id) != null) {
            ImageButton choose = tool(R.drawable.ic_camera, "换照片", INK, v -> photoOptions(recipe));
            choose.setBackground(new android.graphics.drawable.InsetDrawable(
                    oval(Color.WHITE, Color.TRANSPARENT, 0), dp(4)));
            FrameLayout.LayoutParams pos = new FrameLayout.LayoutParams(dp(44), dp(44), Gravity.END | Gravity.BOTTOM);
            pos.setMargins(0, 0, dp(6), dp(6));
            cover.addView(choose, pos);
        }
        contentRoot.addView(cover, new LinearLayout.LayoutParams(FULL, dp(height)));
        if (!dishPhotos.has(recipe) && !recipe.imageUrl.isEmpty()) loadRemotePhoto(photo, recipe.imageUrl);
        else loadLocalPhoto(photo, recipe, dp(height), true);
        if (illustrative(recipe)) {
            contentRoot.addView(text("同类菜品示意图", 12, false, MUTED), space(5, 0));
        }
        contentRoot.addView(label(recipe.name, 26, true), space(14, 6));
        TextView meta = text(formatMeta(recipe), 14, false, GREEN);
        leadingIcon(meta, R.drawable.ic_clock, 16, GREEN);
        contentRoot.addView(meta);
        if (!recipe.summary.isEmpty() && !recipe.summary.startsWith("来自菜单表")) {
            contentRoot.addView(text(recipe.summary, 15, false, MUTED), space(12, 0));
        }
        if (recipe.ingredients.length > 0) {
            LinearLayout ingredients = heading(contentRoot, "准备食材", 20, 18);
            ingredients.addView(text(recipe.ingredients.length + " 种", 14, false, MUTED));
            for (int n = 0; n < recipe.ingredients.length; n++) {
                String item = recipe.ingredients[n];
                String[] parts = item.split("\\s+", 2);
                LinearLayout line = row();
                line.setMinimumHeight(dp(43));
                line.addView(label(parts[0], 16, false), flex());
                if (n < recipe.staples.length) {
                    int gap = pantry.shortfall(recipe.staples[n]);
                    String state = gap == 0 ? "已备" : gap < 0 ? "待核量" : "缺 " + gap + recipe.staples[n].unit;
                    TextView status = text(state, 12, false, gap == 0 ? GREEN : 0xff97551b);
                    status.setPadding(dp(4), 0, dp(14), 0);
                    line.addView(status);
                }
                if (parts.length > 1) line.addView(text(parts[1], 15, false, MUTED));
                contentRoot.addView(line);
                divider(contentRoot);
            }
        }
        if (recipe.steps.length > 0) {
            contentRoot.addView(sectionTitle("做法步骤"));
            for (int i = 0; i < recipe.steps.length; i++) {
                LinearLayout line = row();
                line.setGravity(Gravity.TOP);
                TextView number = text(String.valueOf(i + 1), 14, true, GREEN);
                number.setBackground(oval(MINT, GREEN, 0));
                number.setGravity(Gravity.CENTER);
                line.addView(number, new LinearLayout.LayoutParams(dp(26), dp(26)));
                TextView step = label(recipe.steps[i], 16, false);
                step.setLineSpacing(dp(5), 1);
                step.setPadding(dp(12), dp(2), 0, 0);
                line.addView(step, flex());
                contentRoot.addView(line, space(4, 16));
            }
        }
        if (!recipe.tip.isEmpty()) {
            TextView tip = text(recipe.tip, 15, false, 0xff785016);
            tip.setBackground(roundedRect(0xfffff6de, 8));
            tip.setPadding(dp(14), dp(14), dp(14), dp(14));
            tip.setLineSpacing(dp(4), 1);
            leadingIcon(tip, R.drawable.ic_lightbulb, 20, 0xffac741b);
            contentRoot.addView(tip, space(4, 0));
        }
        bottomBar.setPadding(dp(18), dp(9), dp(18), dp(9));
        TextView plan = command("安排到周计划", R.drawable.ic_calendar_days, GREEN, v -> showArrangeRecipeDialog(recipe));
        bottomBar.addView(plan);
        detailCooked = button("");
        updateDetailCooked();
        detailCooked.setOnClickListener(v -> toggleCooked(recipe));
        LinearLayout.LayoutParams params = flex();
        params.leftMargin = dp(12);
        detailCooked.setMinHeight(dp(48));
        bottomBar.addView(detailCooked, params);
    }

    private void updateDetailCooked() {
        if (detailCooked == null) return;
        boolean done = todayCookedRecipeIds.contains(currentRecipe.id);
        detailCooked.setText(done ? "已做过 · 撤销" : "今天做了");
        detailCooked.setSelected(done);
    }

    private void buildMenuTab() {
        if (menuGroups.isEmpty()) {
            for (String category : MENU_CATEGORIES) menuGroups.put(category, new ArrayList<>());
            for (Recipe recipe : RecipeRepository.FALLBACK_RECIPES) {
                menuGroups.get(RecipeRepository.menuCategory(recipe)).add(recipe);
                String terms = recipeSearchText(recipe);
                if (terms.contains("西红柿") || terms.contains("番茄")) {
                    terms += " " + terms.replace("西红柿", "番茄") + " " + terms.replace("番茄", "西红柿");
                }
                menuSearchIndex.put(recipe.id, terms);
            }
            for (ArrayList<Recipe> group : menuGroups.values()) {
                group.sort(java.util.Comparator.comparing(this::illustrative));
            }
        }
        LinearLayout header = heading(contentRoot, "菜单", 27, 12);
        header.addView(text("共 " + RecipeRepository.FALLBACK_RECIPES.length + " 道", 14, false, MUTED));
        LinearLayout search = row();
        search.setBackground(roundedRect(SURFACE, 8));
        menuSearchInput = input("搜索菜名、食材或标签");
        leadingIcon(menuSearchInput, R.drawable.ic_search, 19, MUTED);
        menuSearchInput.setText(menuSearchText);
        menuSearchInput.setSelection(menuSearchInput.length());
        menuSearchInput.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH);
        menuSearchInput.setOnEditorActionListener((v, action, key) -> {
            hideKeyboard();
            return true;
        });
        menuSearchInput.setMinHeight(dp(48));
        search.addView(menuSearchInput, flex());
        ImageButton clear = tool(R.drawable.ic_x, "清空搜索", MUTED, v -> menuSearchInput.setText(""));
        clear.setVisibility(menuSearchText.isEmpty() ? View.GONE : View.VISIBLE);
        search.addView(clear);
        contentRoot.addView(search, space(8, 10));

        HorizontalScrollView filters = new HorizontalScrollView(this);
        filters.setHorizontalScrollBarEnabled(false);
        menuFilters = row();
        filters.addView(menuFilters);
        contentRoot.addView(filters, space(0, 6));
        addMenuFilter("");
        addMenuFilter(FAVORITES);
        for (String category : MENU_CATEGORIES) {
            if (!menuGroups.get(category).isEmpty()) addMenuFilter(category);
        }
        menuListRoot = column();
        contentRoot.addView(menuListRoot);
        menuSearchInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable editable) {
                menuSearchText = editable.toString().trim();
                clear.setVisibility(editable.length() == 0 ? View.GONE : View.VISIBLE);
                menuVisibleLimit = MENU_PAGE_SIZE;
                renderMenuList();
            }
        });
        renderMenuList();
    }

    private void addMenuFilter(String category) {
        TextView filter = label(category.isEmpty() ? "全部" : category, 14, true);
        filter.setTag(category);
        filter.setGravity(Gravity.CENTER);
        filter.setMinHeight(dp(40));
        filter.setPadding(dp(15), dp(6), dp(15), dp(6));
        filter.setOnClickListener(v -> {
            selectedMenuCategory = category;
            menuVisibleLimit = MENU_PAGE_SIZE;
            hideKeyboard();
            renderMenuList();
        });
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(WRAP, WRAP);
        params.rightMargin = dp(8);
        menuFilters.addView(filter, params);
    }

    private void hideKeyboard() {
        android.view.inputmethod.InputMethodManager manager =
                getSystemService(android.view.inputmethod.InputMethodManager.class);
        if (manager != null) manager.hideSoftInputFromWindow(contentRoot.getWindowToken(), 0);
        contentRoot.requestFocus();
    }

    private void renderMenuList() {
        for (int i = 0; i < menuFilters.getChildCount(); i++) {
            TextView filter = (TextView) menuFilters.getChildAt(i);
            boolean selected = filter.getTag().equals(selectedMenuCategory);
            filter.setSelected(selected);
            filter.setTextColor(selected ? Color.WHITE : MUTED);
            filter.setBackground(ripple(selected ? GREEN : SURFACE, 22));
            if (selected) {
                HorizontalScrollView strip = (HorizontalScrollView) menuFilters.getParent();
                filter.post(() -> strip.scrollTo(filter.getLeft() - (strip.getWidth() - filter.getWidth()) / 2, 0));
            }
        }
        menuListRoot.removeAllViews();
        String query = menuSearchText.toLowerCase(java.util.Locale.ROOT);
        int total = 0;
        int shown = 0;
        for (String category : MENU_CATEGORIES) {
            boolean favoritesOnly = FAVORITES.equals(selectedMenuCategory);
            if (!favoritesOnly && !selectedMenuCategory.isEmpty() && !selectedMenuCategory.equals(category)) continue;
            ArrayList<Recipe> matches = new ArrayList<>();
            for (Recipe recipe : menuGroups.get(category)) {
                if (favoritesOnly && !favorites.contains(recipe.id)) continue;
                if (menuSearchIndex.get(recipe.id).contains(query)) matches.add(recipe);
            }
            total += matches.size();
            if (matches.isEmpty() || shown >= menuVisibleLimit) continue;
            LinearLayout title = heading(menuListRoot, category, 19, 3);
            title.addView(text(matches.size() + " 道", 13, false, MUTED));
            int columns = getResources().getConfiguration().screenWidthDp >= 600 ? 3 : 2;
            int photoCount = 0;
            while (photoCount < matches.size() && !illustrative(matches.get(photoCount))) {
                photoCount++;
            }
            for (int start = 0; start < photoCount && shown < menuVisibleLimit; start += columns) {
                LinearLayout line = row();
                line.setGravity(Gravity.TOP);
                for (int col = 0; col < columns; col++) {
                    LinearLayout.LayoutParams params = flex();
                    if (col != 0) params.leftMargin = dp(14);
                    if (start + col >= photoCount || shown == menuVisibleLimit) {
                        line.addView(new View(this), params);
                        continue;
                    }
                    line.addView(menuTile(matches.get(start + col), columns), params);
                    shown++;
                }
                menuListRoot.addView(line, space(0, 16));
            }
            // Prefer compact rows to repeating the same example photo across multiple dishes.
            for (int i = photoCount; i < matches.size() && shown < menuVisibleLimit; i++) {
                Recipe recipe = matches.get(i);
                LinearLayout line = row();
                line.setBackground(ripple(Color.TRANSPARENT, 8));
                line.setOnClickListener(v -> showRecipeDetail(recipe));
                line.setMinimumHeight(dp(58));
                line.addView(label(recipe.name, 16, true), flex());
                TextView time = text(recipe.cookTime, 13, false, MUTED);
                time.setPadding(dp(6), 0, dp(8), 0);
                line.addView(time);
                line.addView(menuAddButton(recipe, MINT));
                menuListRoot.addView(line);
                divider(menuListRoot);
                shown++;
            }
        }
        if (shown < total) {
            Button more = button("显示更多菜");
            more.setOnClickListener(v -> {
                menuVisibleLimit += MENU_PAGE_SIZE;
                renderMenuList();
            });
            menuListRoot.addView(more, new LinearLayout.LayoutParams(FULL, dp(48)));
        } else if (shown == 0) {
            TextView empty = text(FAVORITES.equals(selectedMenuCategory) && favorites.isEmpty()
                    ? "还没有收藏的菜" : "没有符合条件的菜", 16, false, MUTED);
            empty.setGravity(Gravity.CENTER);
            menuListRoot.addView(empty, space(46, 12));
            Button reset = actionButton("清除筛选", GREEN, MINT);
            reset.setTextSize(15);
            reset.setOnClickListener(v -> {
                selectedMenuCategory = "";
                menuSearchInput.setText("");
                hideKeyboard();
            });
            menuListRoot.addView(reset, new LinearLayout.LayoutParams(FULL, dp(46)));
        }
    }

    private View menuTile(Recipe recipe, int columns) {
        LinearLayout tile = column();
        tile.setBackground(ripple(Color.TRANSPARENT, 8));
        tile.setOnClickListener(v -> showRecipeDetail(recipe));
        int height = Math.min(175, (getResources().getConfiguration().screenWidthDp - 50) / columns * 3 / 4);
        FrameLayout cover = new FrameLayout(this);
        cover.addView(dishPhoto(recipe, height), new FrameLayout.LayoutParams(FULL, FULL));
        ImageButton add = menuAddButton(recipe, Color.WHITE);
        cover.addView(add, new FrameLayout.LayoutParams(dp(44), dp(44), Gravity.END | Gravity.TOP));
        tile.addView(cover, new LinearLayout.LayoutParams(FULL, dp(height)));
        tile.addView(label(recipe.name, 16, true), space(8, 4));
        TextView meta = text(recipe.cookTime + " · " + recipe.difficulty, 13, false, MUTED);
        leadingIcon(meta, R.drawable.ic_clock, 14, MUTED);
        tile.addView(meta);
        return tile;
    }

    private ImageButton menuAddButton(Recipe recipe, int background) {
        boolean added = containsTodayRecipe(recipe.id);
        ImageButton add = tool(added ? R.drawable.ic_check : R.drawable.ic_plus,
                (added ? "已加入今日 " : "加入今日 ") + recipe.name, added ? Color.WHITE : GREEN,
                v -> addRecommendationToToday(recipe, RecipeRepository.mealCategoryForRecipe(recipe)));
        add.setBackground(new android.graphics.drawable.InsetDrawable(oval(added ? GREEN : background, GREEN, 0), dp(5)));
        add.setPadding(dp(12), dp(12), dp(12), dp(12));
        add.setEnabled(!added);
        return add;
    }

    private String recipeSearchText(Recipe recipe) {
        StringBuilder builder = new StringBuilder();
        appendSearchText(builder, recipe.id);
        appendSearchText(builder, recipe.name);
        appendSearchText(builder, recipe.summary);
        appendSearchText(builder, recipe.cookTime);
        appendSearchText(builder, recipe.difficulty);
        appendSearchText(builder, recipe.tip);

        for (String tag : recipe.tags) {
            appendSearchText(builder, tag);
        }

        for (String ingredient : recipe.ingredients) {
            appendSearchText(builder, ingredient);
        }

        for (String step : recipe.steps) {
            appendSearchText(builder, step);
        }

        return builder.toString().toLowerCase(java.util.Locale.ROOT);
    }

    private void appendSearchText(StringBuilder builder, String value) {
        if (value != null && !value.trim().isEmpty()) {
            builder.append(' ').append(value.trim());
        }
    }

    private void buildSettingsTab() {
        statsChartRoot = column();
        contentRoot.addView(statsChartRoot);
        LinearLayout notifications = heading(contentRoot, "提醒设置", 20, 14);
        renderStatsCharts();
        notifications.addView(tool(R.drawable.ic_refresh_cw, "重新安排提醒", GREEN, v -> {
            scheduleReminders();
            toast("已安排每日提醒和周日采购提醒");
        }));
        reminderTime = settingRow(R.drawable.ic_alarm_clock, "每日菜谱", ReminderScheduler.getReminderTime(this),
                v -> showReminderTimePicker());
        settingRow(R.drawable.ic_shopping_basket, "下周采购", "周日 12:00", v -> {
            openFridge(SHOPPING);
        });
        reminderMode = settingRow(R.drawable.ic_bell, "提醒方式", reminderModeName(), v -> {
            String[] choices = {"普通通知", "闹铃式"};
            new AlertDialog.Builder(this)
                    .setTitle("提醒方式")
                    .setSingleChoiceItems(choices, ReminderScheduler.isAlarmStyle(this) ? 1 : 0,
                            (dialog, which) -> {
                                ReminderScheduler.saveAlarmStyle(this, which == 1);
                                scheduleReminders();
                                reminderMode.setText(reminderModeName());
                                dialog.dismiss();
                            })
                    .setNegativeButton("取消", null)
                    .show();
        });

        contentRoot.addView(sectionTitle("账号与同步"));
        LinearLayout profile = row();
        profile.setOnClickListener(v -> showUserAccountDialog());
        profile.setBackground(ripple(Color.TRANSPARENT, 8));
        profile.addView(profileAvatarView(), new LinearLayout.LayoutParams(dp(46), dp(46)));
        LinearLayout info = column();
        info.setPadding(dp(12), 0, 0, 0);
        info.addView(label(profileDisplayName(), 16, true));
        info.addView(text(profileStatusText(), 13, false, MUTED), space(4, 0));
        profile.addView(info, flex());
        profile.addView(chevron());
        contentRoot.addView(profile, space(6, 12));
        divider(contentRoot);

        LinearLayout config = column();
        config.setVisibility(View.GONE);
        TextView state = settingRow(R.drawable.ic_cloud, "Cloudflare 配置",
                apiClient.isConfigured() ? "已配置" : "未配置", v -> {
                    if (config.getVisibility() == View.VISIBLE) {
                        hideKeyboard();
                        config.setVisibility(View.GONE);
                    } else {
                        config.setVisibility(View.VISIBLE);
                        config.post(() -> contentScrollView.fullScroll(View.FOCUS_DOWN));
                    }
                });
        apiBaseInput = input("https://your-worker.workers.dev");
        apiBaseInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        apiBaseInput.setText(prefs.getString(KEY_API_BASE, BuildConfig.DEFAULT_API_BASE));
        config.addView(apiBaseInput);
        apiTokenInput = input("API Token");
        apiTokenInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        apiTokenInput.setText(prefs.getString(KEY_API_TOKEN, BuildConfig.DEFAULT_API_TOKEN));
        config.addView(apiTokenInput);
        Button save = button("保存配置并刷新");
        save.setOnClickListener(v -> {
            hideKeyboard();
            saveConfig();
            state.setText(apiClient.isConfigured() ? "已配置" : "未配置");
            config.setVisibility(View.GONE);
        });
        config.addView(save, new LinearLayout.LayoutParams(FULL, dp(48)));
        contentRoot.addView(config, space(12, 0));
    }

    private ImageView chevron() {
        ImageView arrow = new ImageView(this);
        arrow.setImageDrawable(icon(R.drawable.ic_chevron_right, 17, MUTED));
        arrow.setLayoutParams(new LinearLayout.LayoutParams(dp(18), dp(18)));
        return arrow;
    }

    private TextView settingRow(int id, String title, String value, View.OnClickListener action) {
        LinearLayout line = row();
        line.setMinimumHeight(dp(54));
        line.setBackground(ripple(Color.TRANSPARENT, 8));
        line.setOnClickListener(action);
        TextView name = label(title, 15, false);
        leadingIcon(name, id, 19, GREEN);
        line.addView(name, flex());
        TextView status = text(value, 14, false, MUTED);
        status.setPadding(0, 0, dp(5), 0);
        line.addView(status);
        line.addView(chevron());
        contentRoot.addView(line);
        divider(contentRoot);
        return status;
    }

    private TextView profileAvatarView() {
        boolean loggedIn = isUserLoggedIn();
        TextView avatar = label(loggedIn ? profileInitial() : "", 20, true);
        avatar.setGravity(Gravity.CENTER);
        avatar.setTextColor(Color.WHITE);
        avatar.setBackground(oval(loggedIn ? GREEN : MINT, Color.TRANSPARENT, 0));
        if (!loggedIn) {
            avatar.setForeground(new android.graphics.drawable.InsetDrawable(
                    icon(R.drawable.ic_user_round, 24, GREEN), dp(11)));
        }
        avatar.setContentDescription("用户头像，点击管理登录");
        avatar.setClickable(true);
        avatar.setFocusable(true);
        avatar.setOnClickListener(v -> showUserAccountDialog());
        return avatar;
    }

    private String profileInitial() {
        String name = profileDisplayName();
        return name.isEmpty() ? "饭" : name.substring(0, 1);
    }

    private String profileDisplayName() {
        if (!isUserLoggedIn()) {
            return "未登录";
        }

        String name = prefs.getString(KEY_USER_DISPLAY_NAME, "").trim();
        return name.isEmpty() ? "小饭谱用户" : name;
    }

    private String profileStatusText() {
        String cloudStatus = apiClient != null && apiClient.isConfigured()
                ? "Cloudflare 已配置"
                : "Cloudflare 未配置";
        return (isUserLoggedIn() ? "已登录" : "本机使用") + " · " + cloudStatus;
    }

    private boolean isUserLoggedIn() {
        return prefs.getBoolean(KEY_USER_LOGGED_IN, false);
    }

    private void showUserAccountDialog() {
        CookingStats logs = cookingHistory();
        Report snapshot = logs.report(Range.ALL, logs.today);
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(22), dp(12), dp(22), 0);

        TextView name = label(profileDisplayName(), 19, true);
        panel.addView(name);

        TextView subtitle = label(profileStatusText(), 13, false);
        subtitle.setTextColor(Color.rgb(116, 111, 102));
        subtitle.setPadding(0, dp(4), 0, dp(8));
        panel.addView(subtitle);

        addProfileInfoRow(panel, "累计做饭", snapshot.cookDayCount + " 天");
        addProfileInfoRow(panel, "不同菜品", snapshot.recipeCounts.size() + " 道");
        addProfileInfoRow(panel, "今日提醒", ReminderScheduler.getReminderTime(this));
        addProfileInfoRow(panel, "提醒方式", ReminderScheduler.isAlarmStyle(this) ? "闹铃式" : "普通通知");
        addProfileInfoRow(panel, "同步模式", apiClient != null && apiClient.isConfigured() ? "Cloudflare" : "本机记录");

        Button exportButton = actionButton("导出用户数据 CSV", Color.rgb(58, 93, 124), Color.rgb(237, 244, 250));
        exportButton.setTextSize(14);
        LinearLayout.LayoutParams exportParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(46)
        );
        exportParams.setMargins(0, dp(12), 0, 0);
        panel.addView(exportButton, exportParams);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("用户信息")
                .setView(panel)
                .setNegativeButton("关闭", null)
                .setPositiveButton(isUserLoggedIn() ? "切换账号" : "登录", null)
                .setNeutralButton(isUserLoggedIn() ? "退出登录" : null, null)
                .create();

        dialog.setOnShowListener(view -> {
            exportButton.setOnClickListener(button -> {
                dialog.dismiss();
                startUserDataExport();
            });

            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(button -> {
                dialog.dismiss();
                showLoginDialog();
            });

            if (isUserLoggedIn()) {
                dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(button -> {
                    logoutUser();
                    dialog.dismiss();
                });
            }
        });
        dialog.show();
    }

    private void showLoginDialog() {
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(22), dp(12), dp(22), 0);

        TextView hint = label("输入昵称或账号名，用来显示在头像和用户信息里。", 13, false);
        hint.setTextColor(Color.rgb(116, 111, 102));
        hint.setPadding(0, 0, 0, dp(10));
        panel.addView(hint);

        EditText nameInput = input("例如：小饭谱用户");
        if (isUserLoggedIn()) {
            nameInput.setText(profileDisplayName());
            nameInput.setSelection(nameInput.getText().length());
        }
        panel.addView(nameInput);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(isUserLoggedIn() ? "切换账号" : "登录")
                .setView(panel)
                .setNegativeButton("取消", null)
                .setPositiveButton("保存", null)
                .create();

        dialog.setOnShowListener(view -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(button -> {
            String name = nameInput.getText().toString().trim();

            if (name.isEmpty()) {
                toast("请输入昵称或账号名");
                return;
            }

            prefs.edit()
                    .putBoolean(KEY_USER_LOGGED_IN, true)
                    .putString(KEY_USER_DISPLAY_NAME, name)
                    .apply();
            toast("已登录：" + name);
            dialog.dismiss();
            selectTab(TAB_SETTINGS);
        }));
        dialog.show();
    }

    private void logoutUser() {
        prefs.edit()
                .putBoolean(KEY_USER_LOGGED_IN, false)
                .remove(KEY_USER_DISPLAY_NAME)
                .apply();
        toast("已退出登录");
        selectTab(TAB_SETTINGS);
    }

    private void startUserDataExport() {
        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("text/csv");
        intent.putExtra(Intent.EXTRA_TITLE, "xiaofanpu-user-data-" + todayDateKey() + ".csv");

        try {
            startActivityForResult(intent, REQUEST_EXPORT_USER_DATA_CSV);
        } catch (Exception error) {
            toast("无法打开文件保存器：" + error.getMessage());
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == REQUEST_PHOTO) {
            Recipe recipe = RecipeRepository.getRecipeById(pendingPhotoId);
            pendingPhotoId = null;
            if (resultCode != RESULT_OK || data == null || data.getData() == null || recipe == null) return;
            Uri uri = data.getData();
            photoExecutor.execute(() -> {
                try {
                    dishPhotos.importFrom(recipe, uri);
                    mainHandler.post(() -> refreshPhoto(recipe));
                } catch (Exception error) {
                    mainHandler.post(() -> toast("照片读取失败，请选择 20 MB 以内的图片"));
                }
            });
            return;
        }
        if (requestCode == REQUEST_EXPORT_USER_DATA_CSV) {
            if (resultCode == RESULT_OK && data != null && data.getData() != null) {
                exportUserDataCsv(data.getData());
            } else {
                toast("已取消导出");
            }
        }
    }

    private void exportUserDataCsv(Uri uri) {
        try (OutputStream outputStream = getContentResolver().openOutputStream(uri)) {
            if (outputStream == null) {
                toast("无法写入文件");
                return;
            }

            outputStream.write(("\uFEFF" + buildUserDataCsv()).getBytes(StandardCharsets.UTF_8));
            toast("用户数据已导出");
        } catch (Exception error) {
            toast("导出失败：" + error.getMessage());
        }
    }

    private String buildUserDataCsv() {
        StringBuilder builder = new StringBuilder();
        appendCsvRow(builder, "数据类型", "日期", "分类", "名称", "值", "菜品ID", "菜名", "状态", "次数", "备注");

        CookingStats logs = cookingHistory();
        Report snapshot = logs.report(Range.ALL, logs.today);
        appendCsvRow(builder, "基本信息", todayDateKey(), "", "用户", profileDisplayName(), "", "", "", "", isUserLoggedIn() ? "已登录" : "未登录");
        appendCsvRow(builder, "基本信息", todayDateKey(), "", "累计做饭天数", String.valueOf(snapshot.cookDayCount), "", "", "", "", "");
        appendCsvRow(builder, "基本信息", todayDateKey(), "", "累计记录", String.valueOf(snapshot.totalCount), "", "", "", "", "");
        appendCsvRow(builder, "基本信息", todayDateKey(), "", "不同菜品", String.valueOf(snapshot.recipeCounts.size()), "", "", "", "", "");
        appendCsvRow(builder, "基本信息", todayDateKey(), "", "连续做饭天数", String.valueOf(logs.currentStreak), "", "", "", "", "");
        appendCsvRow(builder, "基本信息", todayDateKey(), "", "本周做饭天数", String.valueOf(logs.weekCookDays), "", "", "", "", "");
        appendCsvRow(builder, "设置", todayDateKey(), "提醒", "每日提醒时间", ReminderScheduler.getReminderTime(this), "", "", "", "", ReminderScheduler.isAlarmStyle(this) ? "闹铃式" : "普通通知");
        appendCsvRow(builder, "设置", todayDateKey(), "Cloudflare", "API Base", prefs.getString(KEY_API_BASE, BuildConfig.DEFAULT_API_BASE), "", "", "", "", apiClient != null && apiClient.isConfigured() ? "已配置" : "未配置");
        appendCsvRow(builder, "设置", todayDateKey(), "Cloudflare", "API Token", prefs.getString(KEY_API_TOKEN, BuildConfig.DEFAULT_API_TOKEN).trim().isEmpty() ? "未设置" : "已设置", "", "", "", "", "未导出明文");
        for (Pantry.Amount a : pantry.sorted()) {
            appendCsvRow(builder, "食材", a.bought, "冰箱", a.name, a.display(), "", "", "", "", a.useBy);
        }

        for (String id : favorites) {
            Recipe saved = RecipeRepository.getRecipeById(id);
            if (saved != null) appendCsvRow(builder, "收藏", "", "", "", "", id, saved.name, "", "", "");
        }
        appendTodayPushCsvRows(builder);
        appendWeekPlanCsvRows(builder);
        appendCookLogCsvRows(builder);
        appendRankingCsvRows(builder, "蔬菜/配菜频次", snapshot.vegetableCounts);
        appendRankingCsvRows(builder, "肉类频次", snapshot.meatCounts);
        appendRecipeRankingCsvRows(builder, snapshot.recipeCounts, snapshot.recipeNames);

        return builder.toString();
    }

    private void appendTodayPushCsvRows(StringBuilder builder) {
        for (int index = 0; index < todayPushRecipes.size(); index += 1) {
            Recipe recipe = todayPushRecipes.get(index);
            appendCsvRow(
                    builder,
                    "今日推送",
                    todayDateKey(),
                    categoryForTodayRow(index),
                    "今日第 " + (index + 1) + " 道",
                    "",
                    recipe.id,
                    recipe.name,
                    todayCookedRecipeIds.contains(recipe.id) ? "已做" : "未做",
                    "",
                    formatMeta(recipe)
            );
        }
    }

    private void appendWeekPlanCsvRows(StringBuilder builder) {
        for (int offset = 0; offset < 7; offset += 1) {
            if (offset == 0) {
                for (Recipe recipe : todayPushRecipes) {
                    appendWeekPlanRecipeCsvRow(builder, 0, RecipeRepository.mealCategoryForRecipe(recipe), recipe);
                }
                continue;
            }
            Recipe[] recipes = recipesForWeekOffset(offset);
            appendWeekPlanRecipeCsvRow(builder, offset, RecipeRepository.MEAL_CATEGORY_MEAT, recipes[0]);
            appendWeekPlanRecipeCsvRow(builder, offset, RecipeRepository.MEAL_CATEGORY_VEGETABLE, recipes[1]);
            appendWeekPlanRecipeCsvRow(builder, offset, RecipeRepository.MEAL_CATEGORY_SOUP, recipes[2]);
        }
    }

    private void appendWeekPlanRecipeCsvRow(StringBuilder builder, int offset, String category, Recipe recipe) {
        appendCsvRow(
                builder,
                "本周计划",
                dateKeyForOffset(offset),
                category,
                weekLabel(offset),
                "",
                recipe.id,
                recipe.name,
                "",
                "",
                formatMeta(recipe)
        );
    }

    private void appendCookLogCsvRows(StringBuilder builder) {
        JSONArray logs = readLocalCookLogs();

        for (int index = 0; index < logs.length(); index += 1) {
            JSONObject log = logs.optJSONObject(index);

            if (log == null) {
                continue;
            }

            String recipeId = log.optString("recipeId");
            String recipeName = log.optString("recipeName");
            Recipe recipe = RecipeRepository.getRecipeById(recipeId);

            appendCsvRow(
                    builder,
                    "做菜记录",
                    logDateKey(log),
                    recipe == null ? "" : RecipeRepository.mealCategoryForRecipe(recipe),
                    "第 " + (index + 1) + " 条",
                    "",
                    recipeId,
                    recipeName,
                    log.optString("status", "cooked"),
                    "",
                    log.optString("source", "android-local")
            );
        }
    }

    private void appendRankingCsvRows(StringBuilder builder, String section, HashMap<String, Integer> counts) {
        HashMap<String, String> names = new HashMap<>();

        for (String key : counts.keySet()) {
            names.put(key, key);
        }

        appendRankingCsvRows(builder, section, counts, names);
    }

    private void appendRecipeRankingCsvRows(
            StringBuilder builder,
            HashMap<String, Integer> counts,
            HashMap<String, String> names
    ) {
        appendRankingCsvRows(builder, "菜品频次", counts, names);
    }

    private void appendRankingCsvRows(
            StringBuilder builder,
            String section,
            HashMap<String, Integer> counts,
            HashMap<String, String> names
    ) {
        HashMap<String, Integer> remaining = new HashMap<>(counts);
        int rank = 1;

        while (rank <= counts.size()) {
            String best = bestKey(remaining, names);

            if (best.isEmpty()) {
                break;
            }

            appendCsvRow(
                    builder,
                    section,
                    todayDateKey(),
                    "",
                    String.valueOf(rank),
                    valueOrFallback(names.get(best), best),
                    best,
                    valueOrFallback(names.get(best), best),
                    "",
                    String.valueOf(remaining.get(best)),
                    ""
            );
            remaining.remove(best);
            rank += 1;
        }
    }

    private void appendCsvRow(StringBuilder builder, String... values) {
        for (int index = 0; index < values.length; index += 1) {
            if (index > 0) {
                builder.append(',');
            }

            builder.append(csvCell(values[index]));
        }

        builder.append('\n');
    }

    private String csvCell(String value) {
        String safeValue = value == null ? "" : value;
        if (safeValue.trim().matches("(?s)^[=+@-].*")) safeValue = "'" + safeValue;
        return "\"" + safeValue.replace("\"", "\"\"") + "\"";
    }

    private void addProfileInfoRow(LinearLayout card, String title, String value) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(5), 0, 0);

        TextView titleView = label(title, 13, false);
        titleView.setTextColor(Color.rgb(116, 111, 102));
        row.addView(titleView, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));

        TextView valueView = label(value, 13, true);
        valueView.setTextColor(Color.rgb(47, 51, 47));
        row.addView(valueView);

        card.addView(row);
    }

    private void photoOptions(Recipe recipe) {
        String[] choices = dishPhotos.has(recipe) ? new String[]{"选择新照片", "恢复默认图"}
                : new String[]{"从相册选择"};
        new AlertDialog.Builder(this).setTitle("更换「" + recipe.name + "」的照片")
                .setItems(choices, (dialog, index) -> {
                    if (index == 1) {
                        if (dishPhotos.reset(recipe)) refreshPhoto(recipe);
                        return;
                    }
                    pendingPhotoId = recipe.id;
                    Intent pick = new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("image/*")
                            .addCategory(Intent.CATEGORY_OPENABLE);
                    try {
                        startActivityForResult(pick, REQUEST_PHOTO);
                    } catch (android.content.ActivityNotFoundException e) {
                        pendingPhotoId = null;
                        toast("没有可用的图片选择器");
                    }
                }).setNegativeButton("取消", null).show();
    }

    private void refreshPhoto(Recipe recipe) {
        if (isDestroyed()) return;
        menuGroups.clear();
        photos.remove(recipe.imageResId);
        selectTab(selectedTab, contentScrollView.getScrollY());
        toast("菜品照片已更新");
    }

    private boolean illustrative(Recipe recipe) {
        return RecipeRepository.hasIllustrativePhoto(recipe) && !dishPhotos.has(recipe);
    }

    private void loadRemotePhoto(ImageView view, String url) {
        photoExecutor.execute(() -> {
            try {
                Bitmap bitmap = downloadBitmap(url);
                mainHandler.post(() -> {
                    if (view.isAttachedToWindow()) view.setImageBitmap(bitmap);
                });
            } catch (Exception ignored) {
                // Leave the placeholder if the remote photo is unavailable.
            }
        });
    }

    private Bitmap downloadBitmap(String imageUrl) throws Exception {
        HttpURLConnection connection = (HttpURLConnection) new URL(imageUrl).openConnection();
        connection.setConnectTimeout(10000);
        connection.setReadTimeout(10000);
        connection.setInstanceFollowRedirects(true);
        connection.setRequestProperty("User-Agent", "XiaoFanPu Android");

        try (InputStream stream = connection.getInputStream()) {
            Bitmap bitmap = BitmapFactory.decodeStream(stream);

            if (bitmap == null) {
                throw new IllegalStateException("image_decode_failed");
            }

            return bitmap;
        } finally {
            connection.disconnect();
        }
    }

    private void loadApiClient() {
        String apiBase = prefs.getString(KEY_API_BASE, BuildConfig.DEFAULT_API_BASE);
        String apiToken = prefs.getString(KEY_API_TOKEN, BuildConfig.DEFAULT_API_TOKEN);
        apiClient = new ApiClient(apiBase, apiToken);
    }

    private void saveConfig() {
        prefs.edit()
                .putString(KEY_API_BASE, apiBaseInput.getText().toString().trim())
                .putString(KEY_API_TOKEN, apiTokenInput.getText().toString().trim())
                .apply();
        loadApiClient();
        toast("配置已保存");
        fetchStats();
    }

    private void scheduleReminders() {
        requestNotificationPermission();
        ReminderScheduler.scheduleDaily(this);
        ReminderScheduler.scheduleWeeklyShopping(this);
    }

    private String reminderModeName() {
        return ReminderScheduler.isAlarmStyle(this) ? "闹铃式" : "普通通知";
    }

    private void showReminderTimePicker() {
        String[] parts = ReminderScheduler.getReminderTime(this).split(":");
        TimePickerDialog dialog = new TimePickerDialog(this, (view, hour, minute) -> {
            String time = pad(hour) + ":" + pad(minute);
            if (ReminderScheduler.saveReminderTime(this, time)) {
                scheduleReminders();
                reminderTime.setText(time);
                toast("已设置每日 " + time + " 提醒");
            }
        }, Integer.parseInt(parts[0]), Integer.parseInt(parts[1]), true);
        dialog.setTitle("每日菜谱提醒");
        dialog.show();
    }

    private void markCooked(Recipe recipe, List<Pantry.Amount> used) {
        boolean insertedLocal = recordLocalCookLog(recipe, used);
        if (!insertedLocal) return;
        todayCookedRecipeIds.add(recipe.id);
        refreshTodayListIfVisible();

        if (!apiClient.isConfigured()) {
            toast(used.isEmpty() ? "已记录到本机" : "已记录并扣减库存");
            return;
        }

        executor.execute(() -> {
            try {
                apiClient.createCookLog(recipe);
                mainHandler.post(() -> {
                    toast("已记录");
                    fetchStats();
                });
            } catch (Exception error) {
                mainHandler.post(() -> {
                    toast("已记录到本机，云端同步失败：" + error.getMessage());
                    fetchStats();
                });
            }
        });
    }

    private void toggleCooked(Recipe recipe) {
        if (recipe == null || deletingLogs.contains(recipe.id)) return;
        if (todayCookedRecipeIds.contains(recipe.id)) {
            if (canRestoreCooked(recipe)) unmarkCooked(recipe, true);
            return;
        }
        Pantry.Match match = pantry.match(recipe, dateKeyForOffset(2));
        if (match.used.isEmpty()) {
            markCooked(recipe, Collections.emptyList());
            return;
        }
        List<String> lines = new ArrayList<>();
        for (Pantry.Amount a : match.used) lines.add(a.name + "   " + a.display());
        if (!match.unmeasured.isEmpty()) lines.add("未扣减：" + String.join("、", match.unmeasured));
        if (!match.missing.isEmpty()) lines.add("库存不足：" + String.join("、", match.missing));
        new AlertDialog.Builder(this).setTitle("记录并扣减库存？")
                .setMessage(String.join("\n", lines))
                .setNegativeButton("取消", null)
                .setNeutralButton("只记录", (d, w) -> markCooked(recipe, Collections.emptyList()))
                .setPositiveButton("确认扣减", (d, w) -> markCooked(recipe, match.used)).show();
    }

    private boolean canRestoreCooked(Recipe recipe) {
        JSONArray logs = readLocalCookLogs();
        for (int i = 0; i < logs.length(); i++) {
            JSONObject log = logs.optJSONObject(i);
            if (log == null || !recipe.id.equals(log.optString("recipeId"))
                    || !todayDateKey().equals(logDateKey(log)) || !isCookedStatus(log.optString("status"))) continue;
            try {
                pantry.checkRestore(Pantry.decode(log.optString("stockUsed", "[]")));
            } catch (org.json.JSONException | IllegalArgumentException e) {
                toast("未撤销：" + e.getMessage());
                return false;
            }
        }
        return true;
    }

    private void unmarkCooked(Recipe recipe, boolean showToast) {
        if (!deletingLogs.add(recipe.id)) return;
        String date = todayDateKey();
        Runnable finish = () -> {
            deletingLogs.remove(recipe.id);
            boolean restored = removeLocalCookLog(recipe, date);
            refreshTodayCookedRecipeIds();
            refreshTodayListIfVisible();
            if (showToast && restored) toast("已撤销，食材已退回冰箱");
            else if (showToast && !restored) toast("已取消记录");
        };
        if (!apiClient.isConfigured()) {
            finish.run();
            return;
        }
        // Keep both the local record and its stock delta until the server accepts deletion.
        executor.execute(() -> {
            try {
                apiClient.deleteCookLog(recipe, date);
                mainHandler.post(() -> {
                    finish.run();
                    fetchStats();
                });
            } catch (Exception error) {
                mainHandler.post(() -> {
                    deletingLogs.remove(recipe.id);
                    toast("云端取消失败，做饭记录和库存已保留");
                });
            }
        });
    }

    private void fetchStats() {
        if (!apiClient.isConfigured()) {
            renderStatsCharts();
            return;
        }
        ApiClient client = apiClient;
        runAsync(() -> {
            JSONArray logs = client.getAllCookLogs();
            mainHandler.post(() -> {
                if (client != apiClient || isDestroyed()) return;
                mergeRemoteCookLogs(logs);
                refreshTodayCookedRecipeIds();
                renderStatsCharts();
                refreshTodayListIfVisible();
            });
        }, "刷新统计失败");
    }

    private void refreshTodayListIfVisible() {
        if (showingRecipeDetail) {
            selectTab(selectedTab, contentScrollView.getScrollY());
        } else if (selectedTab == TAB_TODAY) {
            selectTab(TAB_TODAY, contentScrollView.getScrollY());
        }
    }

    private void runAsync(ThrowingRunnable runnable, String failureTitle) {
        executor.execute(() -> {
            try {
                runnable.run();
            } catch (Exception error) {
                mainHandler.post(() -> toast(failureTitle + "：" + error.getMessage()));
            }
        });
    }

    private boolean recordLocalCookLog(Recipe recipe, List<Pantry.Amount> used) {
        JSONArray logs = readLocalCookLogs();
        String date = todayDateKey();

        for (int index = 0; index < logs.length(); index += 1) {
            JSONObject log = logs.optJSONObject(index);

            if (log == null) {
                continue;
            }

            if (date.equals(logDateKey(log))
                    && recipe.id.equals(log.optString("recipeId"))
                    && isCookedStatus(log.optString("status"))) {
                renderStatsCharts();
                return false;
            }
        }

        JSONObject log = new JSONObject();

        try {
            log.put("date", date);
            log.put("recipeId", recipe.id);
            log.put("recipeName", recipe.name);
            log.put("status", "cooked");
            log.put("source", "android-local");
            log.put("createdAt", System.currentTimeMillis());
            log.put("stockUsed", Pantry.encode(used));
            pantry.deduct(used);
        } catch (Exception error) {
            toast("本机记录失败");
            return false;
        }

        logs.put(log);
        saveStock(prefs.edit().putString(KEY_LOCAL_COOK_LOGS, logs.toString())).apply();
        renderStatsCharts();
        return true;
    }

    private boolean removeLocalCookLog(Recipe recipe, String date) {
        JSONArray logs = readLocalCookLogs();
        JSONArray nextLogs = new JSONArray();
        boolean removed = false;
        boolean restored = false;
        for (int i = 0; i < logs.length(); i++) {
            JSONObject log = logs.optJSONObject(i);
            if (log == null) continue;
            if (!date.equals(logDateKey(log)) || !recipe.id.equals(log.optString("recipeId"))
                    || !isCookedStatus(log.optString("status"))) {
                nextLogs.put(log);
                continue;
            }
            if (!removed) {
                try {
                    List<Pantry.Amount> used = Pantry.decode(log.optString("stockUsed", "[]"));
                    pantry.restore(used);
                    restored = !used.isEmpty();
                } catch (org.json.JSONException | IllegalArgumentException e) {
                    toast("库存单位或数量已变更，请手动核对：" + recipe.name);
                }
            }
            removed = true;
        }
        if (removed) {
            saveStock(prefs.edit().putString(KEY_LOCAL_COOK_LOGS, nextLogs.toString())).apply();
            renderStatsCharts();
        }
        return restored;
    }

    private JSONArray readLocalCookLogs() {
        try {
            return new JSONArray(prefs.getString(KEY_LOCAL_COOK_LOGS, "[]"));
        } catch (Exception error) {
            return new JSONArray();
        }
    }

    private void refreshTodayCookedRecipeIds() {
        todayCookedRecipeIds.clear();
        JSONArray logs = readLocalCookLogs();
        String date = todayDateKey();

        for (int index = 0; index < logs.length(); index += 1) {
            JSONObject log = logs.optJSONObject(index);

            if (log == null || !date.equals(logDateKey(log)) || !isCookedStatus(log.optString("status"))) {
                continue;
            }

            String recipeId = log.optString("recipeId");

            if (!recipeId.isEmpty()) {
                todayCookedRecipeIds.add(recipeId);
            }
        }
    }

    private void mergeRemoteCookLogs(JSONArray remoteLogs) {
        if (remoteLogs == null || remoteLogs.length() == 0) {
            return;
        }

        JSONArray localLogs = readLocalCookLogs();
        JSONArray mergedLogs = new JSONArray();
        HashSet<String> knownKeys = new HashSet<>();
        boolean changed = false;

        for (int index = 0; index < localLogs.length(); index += 1) {
            JSONObject log = localLogs.optJSONObject(index);

            if (log == null) {
                continue;
            }

            String key = cookLogKey(log);

            if (!key.isEmpty()) {
                knownKeys.add(key);
            }

            mergedLogs.put(log);
        }

        for (int index = 0; index < remoteLogs.length(); index += 1) {
            JSONObject remoteLog = remoteLogs.optJSONObject(index);

            if (remoteLog == null) {
                continue;
            }

            String key = cookLogKey(remoteLog);

            if (key.isEmpty() || knownKeys.contains(key)) {
                continue;
            }

            JSONObject normalized = normalizedRemoteCookLog(remoteLog);

            if (normalized.length() == 0) {
                continue;
            }

            knownKeys.add(key);
            mergedLogs.put(normalized);
            changed = true;
        }

        if (changed) {
            prefs.edit().putString(KEY_LOCAL_COOK_LOGS, mergedLogs.toString()).apply();
        }
    }

    private JSONObject normalizedRemoteCookLog(JSONObject log) {
        JSONObject normalized = new JSONObject();
        String date = logDateKey(log);
        String recipeId = log.optString("recipeId");

        if (date.isEmpty() || recipeId.isEmpty()) {
            return normalized;
        }

        try {
            normalized.put("date", date);
            normalized.put("recipeId", recipeId);
            normalized.put("recipeName", log.optString("recipeName", recipeId));
            normalized.put("status", log.optString("status", "cooked"));
            normalized.put("source", log.optString("source", "cloud"));

            String createdAt = log.optString("createdAt");
            if (!createdAt.isEmpty()) {
                normalized.put("createdAt", createdAt);
            }
        } catch (Exception ignored) {
        }

        return normalized;
    }

    private String cookLogKey(JSONObject log) {
        String date = logDateKey(log);
        String recipeId = log.optString("recipeId");
        String status = log.optString("status", "cooked");

        if (date.isEmpty() || recipeId.isEmpty()) {
            return "";
        }

        return date + "|" + recipeId + "|" + status;
    }

    private CookingStats cookingHistory() {
        return new CookingStats(readLocalCookLogs(), LocalDate.now(CHINA_TZ.toZoneId()));
    }

    private void renderStatsCharts() {
        if (statsChartRoot == null) return;
        history = cookingHistory();
        if (statsAnchor != null && statsAnchor.isAfter(history.today)) statsAnchor = null;
        showReport();
    }

    private static final DateTimeFormatter SHORT_DAY = DateTimeFormatter.ofPattern("M月d日");
    private static final DateTimeFormatter FULL_DAY = DateTimeFormatter.ofPattern("yyyy年M月d日");
    private static final DateTimeFormatter MONTH_TITLE = DateTimeFormatter.ofPattern("yyyy年M月");
    private static final int[] HEAT = {0xfff4f8f6, 0xffc6efdf, 0xff80dbba, 0xff19946f, 0xff07664f};

    private void selectReport(Range range, LocalDate date) {
        statsRange = range;
        statsAnchor = date;
        showAllDishes = false;
        showAllIngredients = false;
        showReport();
        contentScrollView.scrollTo(0, 0);
    }

    private void showReport() {
        statsChartRoot.removeAllViews();
        LocalDate anchor = statsAnchor == null ? history.today : statsAnchor;
        Report report = history.report(statsRange, anchor);
        boolean current = !report.end.isBefore(history.today);

        LinearLayout hero = column();
        hero.setPadding(dp(18), 0, dp(18), dp(12));
        hero.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{0xffdef5ee, 0xfff3fbf7}));
        LinearLayout.LayoutParams fullWidth = space(0, 0);
        fullWidth.setMargins(-dp(18), 0, -dp(18), 0);
        statsChartRoot.addView(hero, fullWidth);
        LinearLayout title = heading(hero, "下厨统计", 25, 10);
        title.addView(tool(R.drawable.ic_refresh_cw, "刷新统计", GREEN, v -> {
            fetchStats();
            toast(apiClient.isConfigured() ? "正在刷新统计" : "已刷新本机统计");
        }));
        title.addView(tool(R.drawable.ic_settings, "提醒与账号设置", INK, v ->
                contentScrollView.smoothScrollTo(0, statsChartRoot.getBottom())));
        String[] labels = new String[Range.values().length];
        for (Range range : Range.values()) labels[range.ordinal()] = range.label;
        if (!current) labels[statsRange.ordinal()] = statsRange == Range.MONTH ? "按月"
                : statsRange == Range.YEAR ? "按年" : "按周";
        hero.addView(segmentControl(labels, statsRange.ordinal(), i ->
                selectReport(Range.values()[i], null), 0xdcffffff), space(6, 4));
        addPeriodControls(hero, report, current);
        if (statsRange == Range.MONTH) addHeatCalendar(hero, report);
        else addTrend(hero, report);

        LinearLayout metrics = row();
        addMetric(metrics, report.cookDayCount, "下厨天数");
        addMetricRule(metrics);
        addMetric(metrics, report.totalCount, "做菜次数");
        addMetricRule(metrics);
        addMetric(metrics, report.recipeCounts.size(), "不同菜品");
        statsChartRoot.addView(metrics, space(16, 16));
        divider(statsChartRoot);
        if (report.totalCount == 0) {
            TextView empty = text("这段时间还没有下厨记录", 15, false, MUTED);
            leadingIcon(empty, R.drawable.ic_cooking_pot, 20, GREEN);
            LinearLayout.LayoutParams centered = new LinearLayout.LayoutParams(WRAP, WRAP);
            centered.gravity = Gravity.CENTER_HORIZONTAL;
            centered.setMargins(0, dp(22), 0, dp(22));
            statsChartRoot.addView(empty, centered);
        } else {
            addMixReport(report);
            divider(statsChartRoot);
            addDishRanking(report);
            divider(statsChartRoot);
            addIngredientRanking(report);
        }
        divider(statsChartRoot);
    }

    private void addMetricRule(LinearLayout line) {
        View rule = new View(this);
        rule.setBackgroundColor(RULE);
        line.addView(rule, new LinearLayout.LayoutParams(dp(1), dp(30)));
    }

    private void addPeriodControls(LinearLayout hero, Report report, boolean current) {
        LinearLayout line = row();
        line.setMinimumHeight(dp(46));
        String title;
        if (statsRange == Range.ALL) {
            title = report.totalCount == 0 ? "全部记录" : report.start.format(SHORT_DAY) + " 起";
            if (report.start.getYear() != history.today.getYear()) title = report.start.format(FULL_DAY) + " 起";
            TextView date = label(title, 15, true);
            leadingIcon(date, R.drawable.ic_calendar_days, 17, GREEN);
            line.addView(date, flex());
        } else {
            if (statsRange == Range.WEEK) {
                title = report.start.format(SHORT_DAY) + " 至 " + report.end.format(SHORT_DAY);
                if (report.start.getYear() != history.today.getYear()) {
                    title = report.start.getYear() + "." + report.start.getMonthValue() + "." + report.start.getDayOfMonth()
                            + " 至 " + report.end.getMonthValue() + "." + report.end.getDayOfMonth();
                }
            } else if (statsRange == Range.MONTH) {
                title = report.start.format(MONTH_TITLE);
            } else {
                title = report.start.getYear() + " 年";
            }
            line.addView(periodArrow(report, -1, report.start.isAfter(history.earliest)));
            TextView date = label(title, 15, true);
            date.setMaxLines(1);
            date.setAutoSizeTextTypeUniformWithConfiguration(10, 15, 1, android.util.TypedValue.COMPLEX_UNIT_SP);
            date.setGravity(Gravity.CENTER);
            line.addView(date, flex());
            line.addView(periodArrow(report, 1, !current));
        }
        String streak = current ? "连续 " + history.currentStreak + " 天" : "最长 " + report.longestStreak + " 天";
        TextView badge = text(streak, 12, true, GREEN);
        leadingIcon(badge, R.drawable.ic_flame, 15, 0xffe96b40);
        badge.setBackground(roundedRect(Color.WHITE, 20));
        badge.setPadding(dp(9), dp(6), dp(9), dp(6));
        line.addView(badge);
        hero.addView(line, space(3, 2));
    }

    private ImageButton periodArrow(Report report, int offset, boolean enabled) {
        String unit = report.range == Range.WEEK ? "周" : report.range == Range.MONTH ? "月" : "年";
        ImageButton arrow = tool(R.drawable.ic_chevron_right, (offset < 0 ? "上一" : "下一") + unit, GREEN,
                v -> selectReport(report.range, report.range.shift(report.start, offset)));
        if (offset < 0) arrow.setRotation(180);
        arrow.setEnabled(enabled);
        arrow.setAlpha(enabled ? 1f : .24f);
        return arrow;
    }

    private void addTrend(LinearLayout hero, Report report) {
        if (report.bars.isEmpty()) return;
        int max = 1;
        for (Mix bar : report.bars.values()) max = Math.max(max, bar.totalCount);
        boolean weekly = report.range == Range.WEEK;
        LinearLayout line = row();
        int available = getResources().getConfiguration().screenWidthDp - 36;
        int minWidth = report.range == Range.ALL ? 68 : weekly ? 36 : 23;
        boolean scroll = report.bars.size() * minWidth > available;
        for (Map.Entry<LocalDate, Mix> item : report.bars.entrySet()) {
            LocalDate date = item.getKey();
            Mix mix = item.getValue();
            boolean future = date.isAfter(history.today);
            boolean today = weekly && date.equals(history.today);
            LinearLayout col = column();
            col.setGravity(Gravity.CENTER_HORIZONTAL);
            col.setBackground(ripple(Color.TRANSPARENT, 8));
            String label = weekly ? WEEKDAY_LABELS[date.getDayOfWeek().getValue() % 7]
                    : report.range == Range.YEAR ? date.getMonthValue() + "月" : date.getYear() + "年";
            String description = weekly ? date.format(FULL_DAY) : report.range == Range.YEAR ?
                    date.format(MONTH_TITLE) : label;
            col.setContentDescription(description + (future ? "，未到" : "，" + mix.totalCount + " 道菜"));
            if (!future) col.setOnClickListener(v -> {
                if (weekly) showCookDay(date);
                else selectReport(report.range == Range.YEAR ? Range.MONTH : Range.YEAR, date);
            });

            int height = dp(84);
            FrameLayout plot = new FrameLayout(this);
            TextView value = text(future ? "" : String.valueOf(mix.totalCount), 13, mix.totalCount > 0,
                    mix.totalCount > 0 ? INK : MUTED);
            value.setGravity(Gravity.CENTER);
            value.setSingleLine();
            value.setAutoSizeTextTypeUniformWithConfiguration(9, 13, 1, android.util.TypedValue.COMPLEX_UNIT_SP);
            FrameLayout.LayoutParams pos = new FrameLayout.LayoutParams(FULL, dp(21), Gravity.BOTTOM);
            pos.bottomMargin = Math.round((float) height * mix.totalCount / max) + dp(4);
            plot.addView(StatsGraphics.column(this, mix, max, height), new FrameLayout.LayoutParams(FULL, FULL));
            plot.addView(value, pos);
            col.addView(plot, new LinearLayout.LayoutParams(FULL, height + dp(26)));
            TextView axis = text(label, 12, today, today ? GREEN : MUTED);
            if (report.range == Range.YEAR) {
                axis.setSingleLine();
                axis.setAutoSizeTextTypeUniformWithConfiguration(9, 11, 1, android.util.TypedValue.COMPLEX_UNIT_DIP);
                axis.setMinHeight(dp(17));
            }
            axis.setGravity(Gravity.CENTER);
            col.addView(axis, space(7, weekly ? 5 : 0));
            if (weekly) {
                boolean cooked = mix.totalCount > 0;
                TextView day = text(String.valueOf(date.getDayOfMonth()), 12, today, today ? GREEN : MUTED);
                day.setGravity(Gravity.CENTER);
                day.setBackground(oval(cooked ? GREEN : Color.WHITE, GREEN, today ? 1 : 0));
                if (cooked) {
                    day.setText("");
                    day.setCompoundDrawables(icon(R.drawable.ic_check, 16, Color.WHITE), null, null, null);
                    day.setPadding(dp(5), 0, 0, 0);
                }
                col.addView(day, new LinearLayout.LayoutParams(dp(26), dp(26)));
            }
            if (future) col.setAlpha(.48f);
            line.addView(col, scroll ? new LinearLayout.LayoutParams(dp(minWidth), WRAP) : flex());
        }
        if (scroll) {
            HorizontalScrollView viewport = new HorizontalScrollView(this);
            viewport.setHorizontalScrollBarEnabled(false);
            viewport.addView(line);
            hero.addView(viewport);
            if (report.range == Range.ALL || (report.range == Range.YEAR && report.end.getYear() == history.today.getYear()
                    && history.today.getMonthValue() > 7)) viewport.post(() -> viewport.fullScroll(View.FOCUS_RIGHT));
        } else {
            hero.addView(line);
        }
    }

    private void addHeatCalendar(LinearLayout hero, Report report) {
        LinearLayout days = row();
        for (int i = 1; i <= 7; i++) {
            TextView label = text(WEEKDAY_LABELS[i % 7].substring(1), 12, true, MUTED);
            label.setGravity(Gravity.CENTER);
            days.addView(label, flex());
        }
        hero.addView(days, space(2, 5));
        int offset = report.start.getDayOfWeek().getValue() - 1;
        int length = report.start.lengthOfMonth();
        for (int start = 0; start < offset + length; start += 7) {
            LinearLayout week = row();
            for (int i = 0; i < 7; i++) {
                int num = start + i - offset + 1;
                if (num < 1 || num > length) {
                    week.addView(new View(this), flex());
                    continue;
                }
                LocalDate date = report.start.withDayOfMonth(num);
                boolean today = date.equals(history.today);
                boolean future = date.isAfter(history.today);
                int count = report.dayCount(date);
                int level = Math.min(HEAT.length - 1, count);
                TextView cell = text(String.valueOf(num), 14, today || count > 0,
                        future ? 0xffa5b8b1 : level >= 3 ? Color.WHITE : level == 0 ? MUTED : 0xff064f3c);
                cell.setGravity(Gravity.CENTER);
                cell.setMinHeight(dp(38));
                cell.setContentDescription(date.format(FULL_DAY) + (today ? "，今天" : "")
                        + (future ? "，未到" : "，" + count + " 道菜"));
                int fill = level == 0 ? Color.WHITE : HEAT[level];
                cell.setBackground(roundedRect(future ? Color.TRANSPARENT : fill, 7, 0xff084c3b, today ? 2 : 0));
                if (!future) {
                    cell.setForeground(ripple(Color.TRANSPARENT, 7));
                    cell.setOnClickListener(v -> showCookDay(date));
                }
                LinearLayout.LayoutParams tile = flex();
                tile.setMargins(dp(2), dp(2), dp(2), dp(2));
                week.addView(cell, tile);
            }
            hero.addView(week);
        }
        LinearLayout legend = row();
        legend.addView(text("做菜数", 12, true, MUTED), flex());
        for (int i = 0; i < HEAT.length; i++) {
            View swatch = new View(this);
            swatch.setBackground(roundedRect(i == 0 ? Color.WHITE : HEAT[i], 3, 0xffcadcd6, i == 0 ? 1 : 0));
            LinearLayout.LayoutParams box = new LinearLayout.LayoutParams(dp(12), dp(12));
            box.setMargins(dp(10), 0, dp(4), 0);
            legend.addView(swatch, box);
            legend.addView(text(i == HEAT.length - 1 ? "4+" : String.valueOf(i), 12, false, MUTED));
        }
        hero.addView(legend, space(10, 0));
    }

    private void showCookDay(LocalDate date) {
        List<Dish> dishes = history.dishes(date);
        LinearLayout body = column();
        body.setPadding(dp(18), dp(10), dp(12), dp(16));
        ScrollView scroller = new ScrollView(this);
        scroller.addView(body);
        AlertDialog dialog = new AlertDialog.Builder(this).setView(scroller).create();
        LinearLayout title = heading(body, date.format(FULL_DAY), 20, 0);
        title.addView(tool(R.drawable.ic_x, "关闭", MUTED, v -> dialog.dismiss()));
        String weekday = WEEKDAY_LABELS[date.getDayOfWeek().getValue() % 7];
        String summary = dishes.isEmpty() ? "没有下厨记录" : "做了 " + dishes.size() + " 道菜";
        body.addView(text(weekday + "  ·  " + summary, 14, true, GREEN), space(0, 12));
        for (Dish dish : dishes) {
            divider(body);
            LinearLayout line = row();
            line.setPadding(0, dp(10), 0, dp(10));
            if (dish.recipe != null) {
                line.addView(dishPhoto(dish.recipe, 54), new LinearLayout.LayoutParams(dp(66), dp(54)));
                line.setBackground(ripple(Color.TRANSPARENT, 8));
                line.setOnClickListener(v -> {
                    dialog.dismiss();
                    showRecipeDetail(dish.recipe);
                });
            }
            LinearLayout info = column();
            info.setPadding(dp(12), 0, dp(4), 0);
            info.addView(label(dish.name, 16, true));
            String category = CookingStats.CATEGORIES[dish.category];
            String time = dish.recipe == null ? "" : "  ·  " + dish.recipe.cookTime;
            info.addView(text(category + time, 13, false,
                    dish.recipe == null ? MUTED : mealCategoryColor(category)), space(5, 0));
            line.addView(info, flex());
            if (dish.recipe != null) line.addView(chevron());
            body.addView(line);
        }
        dialog.show();
        if (dialog.getWindow() != null) dialog.getWindow().setBackgroundDrawable(roundedRect(Color.WHITE, 8));
    }

    private void showReportDays(Report report) {
        List<LocalDate> dates = history.recordedDays(report);
        if (dates.size() == 1) {
            showCookDay(dates.get(0));
            return;
        }
        String[] labels = new String[dates.size()];
        for (int i = 0; i < dates.size(); i++) {
            LocalDate date = dates.get(i);
            labels[i] = date.format(FULL_DAY) + "   " + WEEKDAY_LABELS[date.getDayOfWeek().getValue() % 7]
                    + "   ·   " + history.countOn(date) + " 道";
        }
        new AlertDialog.Builder(this).setTitle("下厨明细 · " + dates.size() + " 天")
                .setItems(labels, (dialog, i) -> showCookDay(dates.get(i)))
                .setNegativeButton("关闭", null).show();
    }

    private void addMixReport(Report report) {
        LinearLayout panel = row();
        panel.setBackground(ripple(Color.TRANSPARENT, 8));
        panel.setOnClickListener(v -> showReportDays(report));
        FrameLayout chart = new FrameLayout(this);
        chart.addView(StatsGraphics.ring(this, report), new FrameLayout.LayoutParams(FULL, FULL));
        LinearLayout center = column();
        center.setGravity(Gravity.CENTER);
        TextView ratio = label(String.format(java.util.Locale.CHINA, "%.1f", (double) report.totalCount / report.cookDayCount), 21, true);
        ratio.setGravity(Gravity.CENTER);
        ratio.setSingleLine();
        ratio.setAutoSizeTextTypeUniformWithConfiguration(11, 21, 1, android.util.TypedValue.COMPLEX_UNIT_SP);
        center.addView(ratio, new LinearLayout.LayoutParams(dp(64), dp(28)));
        TextView caption = text("日均道数", 11, false, MUTED);
        caption.setGravity(Gravity.CENTER);
        center.addView(caption, new LinearLayout.LayoutParams(WRAP, WRAP));
        center.setContentDescription("每个下厨日平均做 " + ratio.getText() + " 道菜");
        chart.addView(center, new FrameLayout.LayoutParams(FULL, FULL));
        boolean compact = getResources().getConfiguration().screenWidthDp < 360
                || getResources().getConfiguration().fontScale > 1.15f;
        int diameter = dp(compact ? 88 : 104);
        LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(diameter, diameter);
        size.rightMargin = dp(compact ? 13 : 22);
        panel.addView(chart, size);
        LinearLayout details = column();
        LinearLayout heading = row();
        heading.addView(label("菜品构成", 17, true), flex());
        heading.addView(text("明细", 13, false, GREEN));
        heading.addView(chevron());
        details.addView(heading, space(0, 4));
        int[] percentages = report.percentages();
        for (int i = 0; i < CookingStats.CATEGORIES.length; i++) {
            if (i == 3 && report.counts[i] == 0) continue;
            LinearLayout line = row();
            View dot = new View(this);
            dot.setBackground(roundedRect(StatsGraphics.COLORS[i], 3));
            line.addView(dot, new LinearLayout.LayoutParams(dp(10), dp(10)));
            TextView category = label(CookingStats.CATEGORIES[i], 14, false);
            category.setPadding(dp(7), 0, 0, 0);
            line.addView(category, flex());
            line.addView(text(report.counts[i] + " 次", 13, false, MUTED));
            TextView share = label(percentages[i] + "%", 14, true);
            share.setGravity(Gravity.END);
            share.setMinWidth(dp(52));
            line.addView(share);
            details.addView(line, space(6, 0));
        }
        panel.addView(details, flex());
        statsChartRoot.addView(panel, space(16, 16));
    }

    private void addDishRanking(Report report) {
        List<String> ids = report.ranked(report.recipeCounts);
        LinearLayout header = heading(statsChartRoot, "常做菜品", 19, 7);
        if (ids.size() > 3) {
            header.addView(expandButton(showAllDishes, v -> {
                showAllDishes = !showAllDishes;
                showReport();
            }));
        }
        int max = report.recipeCounts.get(ids.get(0));
        int limit = showAllDishes ? ids.size() : Math.min(ids.size(), 3);
        for (int i = 0; i < limit; i++) {
            String id = ids.get(i);
            Recipe dish = RecipeRepository.getRecipeById(id);
            LinearLayout line = row();
            line.setPadding(0, dp(6), 0, dp(6));
            line.addView(text(String.valueOf(i + 1), 14, true, i == 0 ? GREEN : MUTED),
                    new LinearLayout.LayoutParams(dp(24), WRAP));
            if (dish != null) {
                line.setBackground(ripple(Color.TRANSPARENT, 8));
                line.setOnClickListener(v -> showRecipeDetail(dish));
                line.addView(dishPhoto(dish, 42), new LinearLayout.LayoutParams(dp(52), dp(42)));
            }
            TextView name = label(report.recipeNames.get(id), 15, true);
            name.setPadding(dp(10), 0, dp(8), 0);
            line.addView(name, flex());
            int count = report.recipeCounts.get(id);
            if (getResources().getConfiguration().screenWidthDp >= 360
                    && getResources().getConfiguration().fontScale <= 1.15f) {
                line.addView(frequencyBar(count, max, 0xff38b392), new LinearLayout.LayoutParams(dp(58), dp(5)));
            }
            TextView amount = label(count + " 次", 14, true);
            amount.setGravity(Gravity.END);
            amount.setPadding(dp(8), 0, dp(4), 0);
            amount.setMinWidth(dp(46));
            line.addView(amount);
            if (dish != null) line.addView(chevron());
            statsChartRoot.addView(line, space(0, i == limit - 1 ? 12 : 0));
        }
    }

    private TextView expandButton(boolean expanded, View.OnClickListener action) {
        TextView button = text(expanded ? "收起" : "全部", 13, false, GREEN);
        button.setCompoundDrawables(null, null, icon(expanded ? R.drawable.ic_chevron_up :
                R.drawable.ic_chevron_down, 16, GREEN), null);
        button.setCompoundDrawablePadding(dp(4));
        button.setMinHeight(dp(44));
        button.setGravity(Gravity.CENTER);
        button.setPadding(dp(10), 0, dp(2), 0);
        button.setBackground(ripple(Color.TRANSPARENT, 8));
        button.setOnClickListener(action);
        return button;
    }

    private LinearLayout frequencyBar(int count, int max, int color) {
        LinearLayout track = row();
        track.setBackground(roundedRect(RULE, 4));
        View fill = new View(this);
        fill.setBackground(roundedRect(color, 4));
        track.addView(fill, new LinearLayout.LayoutParams(0, FULL, count));
        if (count < max) track.addView(new View(this), new LinearLayout.LayoutParams(0, FULL, max - count));
        return track;
    }

    private void addIngredientRanking(Report report) {
        if (report.vegetableCounts.isEmpty() && report.meatCounts.isEmpty()) return;
        LinearLayout title = heading(statsChartRoot, "常用食材", 19, 6);
        if (Math.max(report.vegetableCounts.size(), report.meatCounts.size()) > 3) {
            title.addView(expandButton(showAllIngredients, v -> {
                showAllIngredients = !showAllIngredients;
                showReport();
            }));
        }
        LinearLayout line = row();
        line.setGravity(Gravity.TOP);
        for (boolean veg : new boolean[]{true, false}) {
            HashMap<String, Integer> counts = veg ? report.vegetableCounts : report.meatCounts;
            if (counts.isEmpty()) continue;
            List<String> names = report.ranked(counts);
            int max = counts.get(names.get(0));
            LinearLayout list = column();
            int ink = veg ? GREEN : 0xffbb4d32;
            TextView label = text(veg ? "蔬菜" : "肉类", 14, true, ink);
            leadingIcon(label, veg ? R.drawable.ic_leaf : R.drawable.ic_beef, 17, ink);
            label.setBackground(roundedRect(veg ? MINT : 0xfffff1eb, 6));
            label.setPadding(dp(9), dp(7), 0, dp(7));
            list.addView(label);
            int limit = showAllIngredients ? names.size() : Math.min(3, names.size());
            for (int i = 0; i < limit; i++) {
                String name = names.get(i);
                int count = counts.get(name);
                LinearLayout item = row();
                item.addView(label(name, 14, false), flex());
                item.addView(text(count + " 次", 13, true, ink));
                list.addView(item, space(10, 6));
                list.addView(frequencyBar(count, max, StatsGraphics.COLORS[veg ? 1 : 0]),
                        new LinearLayout.LayoutParams(FULL, dp(5)));
            }
            if (line.getChildCount() > 0) line.addView(new View(this), new LinearLayout.LayoutParams(dp(22), 1));
            line.addView(list, flex());
        }
        statsChartRoot.addView(line, space(2, 20));
    }

    private void addMetric(LinearLayout parent, int count, String title) {
        LinearLayout metric = column();
        TextView amount = label(String.valueOf(count), 21, true);
        amount.setGravity(Gravity.CENTER);
        metric.addView(amount);
        TextView name = text(title, 13, false, MUTED);
        name.setGravity(Gravity.CENTER);
        metric.addView(name, space(5, 0));
        parent.addView(metric, flex());
    }

    private String bestKey(HashMap<String, Integer> counts, HashMap<String, String> names) {
        String bestKey = "";
        int bestCount = -1;

        for (Map.Entry<String, Integer> entry : counts.entrySet()) {
            int count = entry.getValue() == null ? 0 : entry.getValue();
            String name = valueOrFallback(names.get(entry.getKey()), entry.getKey());
            String bestName = bestKey.isEmpty() ? "" : valueOrFallback(names.get(bestKey), bestKey);

            if (count > bestCount || count == bestCount && name.compareTo(bestName) < 0) {
                bestKey = entry.getKey();
                bestCount = count;
            }
        }

        return bestKey;
    }

    private String valueOrFallback(String value, String fallback) {
        return value == null || value.trim().isEmpty() ? fallback : value.trim();
    }

    private String todayDateKey() {
        return dateKeyForOffset(0);
    }

    private String dateKeyForOffset(int offset) {
        Calendar calendar = Calendar.getInstance(CHINA_TZ);
        calendar.add(Calendar.DAY_OF_YEAR, offset);
        return dateKey(calendar);
    }

    private String dateKey(Calendar calendar) {
        int year = calendar.get(Calendar.YEAR);
        int month = calendar.get(Calendar.MONTH) + 1;
        int day = calendar.get(Calendar.DAY_OF_MONTH);
        return year + "-" + pad(month) + "-" + pad(day);
    }

    private String pad(int value) {
        return value < 10 ? "0" + value : String.valueOf(value);
    }

    private void requestNotificationPermission() {
        if (Build.VERSION.SDK_INT < 33) {
            return;
        }

        if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 100);
        }
    }

    private TextView label(String text, int sp, boolean bold) {
        return text(text, sp, bold, INK);
    }

    private TextView text(String value, int sp, boolean bold, int color) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(sp);
        view.setTextColor(color);
        view.setLetterSpacing(0);
        view.setIncludeFontPadding(false);
        if (bold) {
            view.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        }
        return view;
    }

    private LinearLayout row() {
        LinearLayout line = new LinearLayout(this);
        line.setOrientation(LinearLayout.HORIZONTAL);
        line.setGravity(Gravity.CENTER_VERTICAL);
        line.setBaselineAligned(false);
        return line;
    }

    private LinearLayout column() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        return layout;
    }

    private LinearLayout.LayoutParams flex() {
        return new LinearLayout.LayoutParams(0, WRAP, 1);
    }

    private LinearLayout.LayoutParams space(int top, int bottom) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(FULL, WRAP);
        params.setMargins(0, dp(top), 0, dp(bottom));
        return params;
    }

    private void divider(LinearLayout parent) {
        View line = new View(this);
        line.setBackgroundColor(RULE);
        parent.addView(line, new LinearLayout.LayoutParams(FULL, Math.max(1, dp(1) / 2)));
    }

    private Drawable icon(int id, int size, int color) {
        Drawable drawable = getDrawable(id).mutate();
        drawable.setBounds(0, 0, dp(size), dp(size));
        drawable.setTint(color);
        return drawable;
    }

    private void leadingIcon(TextView view, int id, int size, int color) {
        view.setCompoundDrawables(icon(id, size, color), null, null, null);
        view.setCompoundDrawablePadding(dp(6));
        view.setGravity(Gravity.CENTER_VERTICAL);
    }

    private Drawable ripple(int color, int radius) {
        return new RippleDrawable(ColorStateList.valueOf(0x19095540),
                roundedRect(color, radius), roundedRect(Color.WHITE, radius));
    }

    private ImageButton tool(int id, String name, int color, View.OnClickListener click) {
        ImageButton view = new ImageButton(this);
        view.setPadding(dp(10), dp(10), dp(10), dp(10));
        view.setScaleType(ImageView.ScaleType.FIT_CENTER);
        view.setImageDrawable(icon(id, 22, color));
        view.setBackground(ripple(Color.TRANSPARENT, 24));
        view.setContentDescription(name);
        view.setTooltipText(name);
        view.setOnClickListener(click);
        view.setLayoutParams(new LinearLayout.LayoutParams(dp(42), dp(42)));
        return view;
    }

    private TextView command(String title, int id, int color, View.OnClickListener click) {
        TextView view = text(title, 14, true, color);
        leadingIcon(view, id, 17, color);
        view.setMinHeight(dp(44));
        view.setPadding(dp(6), 0, dp(6), 0);
        view.setBackground(ripple(Color.TRANSPARENT, 8));
        view.setOnClickListener(click);
        return view;
    }

    private LinearLayout heading(LinearLayout parent, String title, int sp, int top) {
        LinearLayout line = row();
        line.setMinimumHeight(dp(44));
        line.addView(label(title, sp, true), flex());
        parent.addView(line, space(top, 4));
        return line;
    }

    private TextView sectionTitle(String title) {
        TextView view = label(title, 19, true);
        view.setPadding(0, dp(20), 0, dp(12));
        return view;
    }

    private void buildNavigation() {
        bottomBar.setPadding(dp(8), dp(5), dp(8), dp(6));
        tab("今日", TAB_TODAY, R.drawable.ic_cooking_pot);
        tab("菜单", TAB_USER, R.drawable.ic_book_open);
        tab("冰箱", TAB_FRIDGE, R.drawable.ic_refrigerator);
        tab("我的", TAB_SETTINGS, R.drawable.ic_user_round);
    }

    private void tab(String title, int tab, int iconId) {
        boolean selected = selectedTab == tab;
        int color = selected ? GREEN : MUTED;
        TextView view = text(title, 12, selected, color);
        view.setCompoundDrawables(null, icon(iconId, 23, color), null, null);
        view.setCompoundDrawablePadding(dp(3));
        view.setGravity(Gravity.CENTER);
        view.setMinHeight(dp(51));
        view.setBackground(ripple(Color.TRANSPARENT, 8));
        view.setSelected(selected);
        view.setOnClickListener(v -> selectTab(tab));
        bottomBar.addView(view, flex());
    }

    // Decode smaller previews away from the UI thread. Rebuilt lists can detach while decoding.
    private ImageView photoView() {
        ImageView view = new ImageView(this);
        view.setScaleType(ImageView.ScaleType.CENTER_CROP);
        view.setBackground(roundedRect(SURFACE, 8));
        view.setClipToOutline(true);
        view.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return view;
    }

    private ImageView dishPhoto(Recipe recipe, int height) {
        ImageView view = photoView();
        loadLocalPhoto(view, recipe, Math.max(dp(height), dp(130)), false);
        return view;
    }

    private void loadLocalPhoto(ImageView view, Recipe recipe, int target, boolean detail) {
        int id = recipe.imageResId;
        if (id == 0) return;
        Bitmap cached = photos.get(id);
        if (cached != null) {
            view.setImageBitmap(cached);
            if (!detail || Math.min(cached.getWidth(), cached.getHeight()) >= target) return;
        }
        view.post(() -> {
            if (!view.isAttachedToWindow() || photoExecutor.isShutdown()) return;
            photoExecutor.execute(() -> {
                Bitmap photo = detail ? null : photos.get(id);
                if (photo == null && dishPhotos.has(recipe)) {
                    try {
                        photo = dishPhotos.read(recipe, target);
                    } catch (Exception ignored) {
                        // Fall back to the bundled photo if a local file becomes unreadable.
                    }
                }
                if (photo == null) {
                    BitmapFactory.Options options = new BitmapFactory.Options();
                    options.inJustDecodeBounds = true;
                    BitmapFactory.decodeResource(getResources(), id, options);
                    options.inJustDecodeBounds = false;
                    options.inSampleSize = 1;
                    while (Math.min(options.outWidth, options.outHeight) / (options.inSampleSize * 2) >= target) {
                        options.inSampleSize *= 2;
                    }
                    photo = BitmapFactory.decodeResource(getResources(), id, options);
                    if (photo == null) return;
                }
                Bitmap result = photo;
                mainHandler.post(() -> {
                    if (view.isAttachedToWindow()) {
                        if (!detail) photos.put(id, result);
                        view.setImageBitmap(result);
                    }
                });
            });
        });
    }

    private String formatMeta(Recipe recipe) {
        StringBuilder builder = new StringBuilder();

        appendPart(builder, recipe.servings);
        appendPart(builder, recipe.cookTime);
        appendPart(builder, recipe.difficulty);

        return builder.toString();
    }

    private void appendPart(StringBuilder builder, String value) {
        if (value == null || value.trim().isEmpty()) {
            return;
        }

        if (builder.length() > 0) {
            builder.append(" · ");
        }

        builder.append(value.trim());
    }

    private EditText input(String hint) {
        EditText editText = new EditText(this);
        editText.setHint(hint);
        editText.setTextSize(15);
        editText.setTextColor(INK);
        editText.setHintTextColor(MUTED);
        editText.setSingleLine(true);
        editText.setPadding(dp(12), 0, dp(12), 0);
        editText.setBackground(roundedRect(SURFACE, 8));

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(52)
        );
        params.setMargins(0, 0, 0, dp(10));
        editText.setLayoutParams(params);

        return editText;
    }

    private Button button(String text) {
        Button button = new Button(this);
        button.setText(text);
        button.setTextSize(15);
        button.setAllCaps(false);
        button.setTextColor(Color.WHITE);
        button.setMinHeight(0);
        button.setMinimumHeight(0);
        button.setMinWidth(0);
        button.setMinimumWidth(0);
        button.setLetterSpacing(0);
        button.setStateListAnimator(null);
        button.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        button.setBackground(ripple(GREEN, 8));
        return button;
    }

    private Button actionButton(String text, int textColor, int backgroundColor) {
        Button button = button(text);
        button.setTextSize(12);
        button.setTextColor(textColor);
        button.setPadding(0, 0, 0, 0);
        button.setBackground(ripple(backgroundColor, 8));
        return button;
    }

    private GradientDrawable roundedRect(int color, int radiusDp) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radiusDp));
        return drawable;
    }

    private GradientDrawable roundedRect(int color, int radiusDp, int strokeColor, int strokeDp) {
        GradientDrawable drawable = roundedRect(color, radiusDp);
        drawable.setStroke(dp(strokeDp), strokeColor);
        return drawable;
    }

    private GradientDrawable oval(int color, int strokeColor, int strokeDp) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setShape(GradientDrawable.OVAL);
        drawable.setColor(color);
        drawable.setStroke(dp(strokeDp), strokeColor);
        return drawable;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

    private interface ThrowingRunnable {
        void run() throws Exception;
    }
}
