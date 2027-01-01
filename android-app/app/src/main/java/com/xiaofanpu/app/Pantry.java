package com.xiaofanpu.app;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** One stock balance per ingredient. Zero means present but unmeasured, never out of stock. */
final class Pantry {
    static final String KEY = "pantry_v1";
    static final int MAX = 1000000;
    private static final Pattern ENTRY = Pattern.compile(
            "^([^\\d\\s,，、;；]+?)(?:(\\d+(?:\\.\\d+)?)(千克|公斤|斤|克|kg|g|毫升|ml|升|个|枚|颗|条|根|盒|袋|瓶|把|只)?)?$",
            Pattern.CASE_INSENSITIVE);
    private final Map<String, String> units = new LinkedHashMap<>();
    private final Map<String, Amount> stock = new LinkedHashMap<>();

    Pantry(Recipe[] recipes) {
        for (Recipe recipe : recipes) {
            for (Amount a : recipe.staples) {
                String old = units.put(a.name, a.unit);
                if (old != null && !old.equals(a.unit)) throw new IllegalArgumentException(a.name);
            }
        }
    }

    static String canonical(String input) {
        String name = input.trim();
        switch (name) {
            case "西红柿": case "洋柿子": return "番茄";
            case "马铃薯": case "洋芋": return "土豆";
            case "鸡子": return "鸡蛋";
            case "卷心菜": case "圆白菜": case "甘蓝": return "包菜";
            case "大白菜": return "白菜";
            case "红萝卜": return "胡萝卜";
            case "西蓝花": return "西兰花";
            case "藕": return "莲藕";
            case "莴苣": return "莴笋";
            case "玉米棒": return "玉米";
            case "青菜": case "上海青": return "油菜";
            case "虾": case "大虾": return "鲜虾";
            case "猪瘦肉": case "瘦猪肉": case "猪里脊": case "猪肉丝": return "猪肉";
            case "猪排骨": return "排骨";
            case "鸡翅中": return "鸡翅";
            case "鸡腿肉": case "鸡胸肉": return "鸡肉";
            case "嫩豆腐": case "老豆腐": return "豆腐";
            case "口蘑": return "蘑菇";
            case "凤梨": return "菠萝";
            default: return name;
        }
    }

    static int nextMonday(int dayOfWeek) {
        int days = (java.util.Calendar.MONDAY - dayOfWeek + 7) % 7;
        return days == 0 ? 7 : days;
    }

    static int group(String name) {
        switch (name) {
            case "猪肉": case "五花肉": case "排骨": case "熟肥肠":
            case "鸡肉": case "鸭肉": case "兔肉": case "鸡翅":
            case "鱼片": case "鱼头": case "鲜虾": case "鲤鱼": case "鲈鱼":
            case "黔鱼": case "带鱼": return 0;
            case "鸡蛋": case "鸡蛋干": case "皮蛋": case "豆干": case "豆皮":
            case "豆腐": case "干腐竹": case "牛奶": case "椰奶": case "啤酒":
            case "可乐": case "蒸肉米粉": case "熟花生米": case "粉丝":
            case "盐焗鸡粉": case "剁椒": case "梅干菜": case "酸萝卜":
            case "干辣椒": case "酸菜": case "紫菜": return 2;
            default: return 1;
        }
    }

    static final class Amount {
        final String name;
        final int quantity;
        final String unit;
        final String bought;
        final String useBy;

        Amount(String name, int quantity, String unit) {
            this(name, quantity, unit, "", "");
        }

        Amount(String name, int quantity, String unit, String bought, String useBy) {
            this.name = canonical(name);
            this.quantity = quantity;
            this.unit = unit;
            this.bought = bought;
            this.useBy = useBy;
        }

        Amount withQuantity(int count) {
            return new Amount(name, count, unit, bought, useBy);
        }

        String display() {
            return quantity == 0 ? "待核量" : quantity + " " + unit;
        }

        boolean urgent(String soon) {
            return !useBy.isEmpty() && useBy.compareTo(soon) <= 0;
        }
    }

    String unit(String name) {
        Amount current = get(name);
        return units.getOrDefault(canonical(name), current == null ? "克" : current.unit);
    }

    Amount get(String name) {
        return stock.get(canonical(name));
    }

    Collection<String> knownNames() {
        return units.keySet();
    }

    List<Amount> sorted() {
        List<Amount> list = new ArrayList<>(stock.values());
        list.sort(Comparator.comparing(a -> a.useBy.isEmpty() ? "9999" : a.useBy));
        return list;
    }

    String names() {
        return String.join("、", stock.keySet());
    }

    void remove(String name) {
        stock.remove(canonical(name));
    }

    void put(Amount a) {
        if (a.name.isEmpty() || a.quantity < 0 || a.quantity > MAX || a.unit.isEmpty()) {
            throw new IllegalArgumentException("请核对食材和数量");
        }
        stock.put(a.name, a);
    }

    Amount parse(String input) {
        String raw = input.trim().replace(" ", "");
        Matcher m = ENTRY.matcher(raw);
        if (!m.matches() || raw.matches("^[=+@\\-./].*") || m.group(1).length() > 24) {
            throw new IllegalArgumentException("请核对格式：" + input);
        }
        String name = canonical(m.group(1));
        String u = m.group(3) == null ? unit(name) : m.group(3);
        double q = m.group(2) == null ? 0 : Double.parseDouble(m.group(2));
        if ("千克".equals(u) || "公斤".equals(u) || "kg".equalsIgnoreCase(u)) {
            q *= 1000;
            u = "克";
        } else if ("斤".equals(u)) {
            q *= 500;
            u = "克";
        } else if ("升".equals(u)) {
            q *= 1000;
            u = "毫升";
        } else if ("g".equalsIgnoreCase(u)) u = "克";
        else if ("ml".equalsIgnoreCase(u)) u = "毫升";
        else if ("枚".equals(u)) u = "个";
        if ((m.group(2) != null && q < 1) || q > MAX || Math.rint(q) != q) {
            throw new IllegalArgumentException("请填写正整数，重量可换算为克");
        }
        return new Amount(name, (int) q, u);
    }

    // Preserve unknown legacy names. Do not silently guess the quantity of an unmeasured item.
    static String[] splitEntries(String text) {
        return text.replaceAll("\\s+(?=\\d)", "").replaceAll("(?<=\\d)\\s+(?=(?:克|公斤|千克|斤|个|枚|根|条|颗|毫升|升|袋|把|盒|瓶|只|kg|g|ml)(?:[,，、;；\\s]|$))", "")
                .split("[,，、;；\\s]+");
    }

    void migrate(String legacy) {
        for (String raw : splitEntries(legacy)) {
            if (raw.isEmpty()) continue;
            Amount a;
            try {
                a = parse(raw);
            } catch (IllegalArgumentException e) {
                a = new Amount(raw, 0, unit(raw));
            }
            if (get(a.name) == null || a.quantity != 0) put(a);
        }
    }

    static String encode(Collection<Amount> items) {
        JSONArray rows = new JSONArray();
        try {
            for (Amount a : items) {
                rows.put(new JSONObject().put("name", a.name).put("qty", a.quantity)
                        .put("unit", a.unit).put("bought", a.bought).put("useBy", a.useBy));
            }
        } catch (JSONException error) {
            throw new IllegalStateException(error);
        }
        return rows.toString();
    }

    String encode() {
        return encode(stock.values());
    }

    static List<Amount> decode(String json) throws JSONException {
        JSONArray rows = new JSONArray(json);
        List<Amount> result = new ArrayList<>();
        for (int i = 0; i < rows.length(); i++) {
            JSONObject obj = rows.getJSONObject(i);
            result.add(new Amount(obj.getString("name"), obj.getInt("qty"), obj.getString("unit"),
                    obj.optString("bought"), obj.optString("useBy")));
        }
        return result;
    }

    static final class Match {
        final Recipe recipe;
        final List<String> missing = new ArrayList<>();
        final List<String> unmeasured = new ArrayList<>();
        final List<Amount> used = new ArrayList<>();
        int priority;

        Match(Recipe recipe) {
            this.recipe = recipe;
        }

        String status() {
            if (!missing.isEmpty()) return "缺 " + String.join("、", missing);
            if (!unmeasured.isEmpty()) return "待核量：" + String.join("、", unmeasured);
            return "主料齐全";
        }
    }

    int shortfall(Amount need) {
        Amount have = get(need.name);
        if (have == null) return need.quantity;
        if (have.quantity == 0 || !have.unit.equals(need.unit)) return -1;
        return Math.max(0, need.quantity - have.quantity);
    }

    Match match(Recipe recipe, String soon) {
        Match m = new Match(recipe);
        for (Amount need : recipe.staples) {
            int gap = shortfall(need);
            if (gap < 0) {
                m.unmeasured.add(need.name);
            } else {
                if (gap > 0) m.missing.add(need.name + " " + gap + need.unit);
                if (need.quantity > gap) m.used.add(get(need.name).withQuantity(need.quantity - gap));
            }
            Amount have = get(need.name);
            if (have != null && have.urgent(soon)) m.priority++;
        }
        return m;
    }

    List<Match> ranked(Recipe[] recipes, String soon) {
        List<Match> result = new ArrayList<>();
        for (Recipe recipe : recipes) {
            if (recipe.staples.length > 0) result.add(match(recipe, soon));
        }
        result.sort(Comparator.comparingInt((Match m) -> m.missing.size())
                .thenComparingInt(m -> m.unmeasured.isEmpty() ? 0 : 1)
                .thenComparingInt(m -> -m.priority)
                .thenComparingInt(m -> -m.recipe.staples.length));
        return result;
    }

    static List<Amount> requirements(List<Recipe> plan) {
        Map<String, Amount> totals = new LinkedHashMap<>();
        for (Recipe recipe : plan) {
            for (Amount a : recipe.staples) {
                Amount old = totals.get(a.name);
                totals.put(a.name, old == null ? a : a.withQuantity(old.quantity + a.quantity));
            }
        }
        return new ArrayList<>(totals.values());
    }

    void deduct(List<Amount> used) {
        for (Amount item : used) {
            Amount old = get(item.name);
            if (old == null || !item.unit.equals(old.unit) || old.quantity < item.quantity) {
                throw new IllegalArgumentException("库存已变动，请重新确认");
            }
        }
        for (Amount item : used) {
            Amount old = get(item.name);
            if (old.quantity == item.quantity) remove(item.name);
            else put(old.withQuantity(old.quantity - item.quantity));
        }
    }

    void checkRestore(List<Amount> used) {
        for (Amount item : used) {
            Amount old = get(item.name);
            if (old != null && (old.quantity == 0 || !item.unit.equals(old.unit)
                    || old.quantity + item.quantity > MAX)) {
                throw new IllegalArgumentException("请先核对「" + item.name + "」的单位和余量");
            }
        }
    }

    void restore(List<Amount> used) {
        checkRestore(used);
        for (Amount item : used) {
            Amount old = get(item.name);
            put(old == null ? item : old.withQuantity(old.quantity + item.quantity));
        }
    }
}
