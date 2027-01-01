package com.xiaofanpu.app;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URLEncoder;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;

public class ApiClient {
    private final String apiBase;
    private final String apiToken;

    public ApiClient(String apiBase, String apiToken) {
        this.apiBase = trimTrailingSlash(apiBase);
        this.apiToken = apiToken == null ? "" : apiToken.trim();
    }

    public boolean isConfigured() {
        return apiBase.startsWith("https://");
    }

    public Recipe getTodayRecipe() throws Exception {
        JSONObject response = request("GET", "/api/today", null);
        return RecipeRepository.withDetails(Recipe.fromJson(response.getJSONObject("recipe")));
    }

    public JSONObject createCookLog(Recipe recipe) throws Exception {
        JSONObject body = new JSONObject();
        body.put("recipeId", recipe.id);
        body.put("recipeName", recipe.name);
        body.put("status", "cooked");
        body.put("source", "android");
        return request("POST", "/api/cook-logs", body);
    }

    public JSONObject deleteCookLog(Recipe recipe, String date) throws Exception {
        String path = "/api/cook-logs?recipeId=" + encode(recipe.id)
                + "&date=" + encode(date)
                + "&status=cooked";
        return request("DELETE", path, null);
    }

    public JSONObject getStats() throws Exception {
        return request("GET", "/api/stats", null);
    }

    public JSONObject getCookLogs(int limit) throws Exception {
        return getCookLogs(limit, "");
    }

    JSONObject getCookLogs(int limit, String cursor) throws Exception {
        int safeLimit = Math.max(1, Math.min(limit, 1000));
        String path = "/api/cook-logs?limit=" + safeLimit;
        if (!cursor.isEmpty()) path += "&cursor=" + encode(cursor);
        return request("GET", path, null);
    }

    JSONArray getAllCookLogs() throws Exception {
        JSONArray result = new JSONArray();
        HashSet<String> visited = new HashSet<>();
        String cursor = "";
        do {
            if (!visited.add(cursor)) throw new IllegalStateException("云端记录分页重复");
            if (Thread.currentThread().isInterrupted()) throw new InterruptedException();
            JSONObject response = getCookLogs(1000, cursor);
            JSONArray page = response.getJSONArray("logs");
            for (int i = 0; i < page.length(); i++) result.put(page.get(i));
            // Workers before 1.3 return only the most recent page.
            cursor = response.optString("nextCursor", "");
        } while (!cursor.isEmpty());
        return result;
    }

    private JSONObject request(String method, String path, JSONObject body) throws Exception {
        if (!isConfigured()) {
            throw new IllegalStateException("请先配置 Cloudflare API 地址");
        }

        URL url = new URL(apiBase + path);
        HttpURLConnection connection = (HttpURLConnection) url.openConnection();
        connection.setRequestMethod(method);
        connection.setConnectTimeout(10000);
        connection.setReadTimeout(10000);
        connection.setRequestProperty("Accept", "application/json");

        if (!apiToken.isEmpty()) {
            connection.setRequestProperty("Authorization", "Bearer " + apiToken);
        }

        if (body != null) {
            byte[] data = body.toString().getBytes(StandardCharsets.UTF_8);
            connection.setDoOutput(true);
            connection.setRequestProperty("Content-Type", "application/json; charset=utf-8");
            connection.setRequestProperty("Content-Length", String.valueOf(data.length));

            try (OutputStream stream = connection.getOutputStream()) {
                stream.write(data);
            }
        }

        int status = connection.getResponseCode();
        InputStream responseStream = status >= 200 && status < 300
                ? connection.getInputStream()
                : connection.getErrorStream();

        if (responseStream == null) {
            throw new IllegalStateException("HTTP " + status);
        }

        BufferedReader reader = new BufferedReader(new InputStreamReader(responseStream, StandardCharsets.UTF_8));
        StringBuilder builder = new StringBuilder();
        String line;

        while ((line = reader.readLine()) != null) {
            builder.append(line);
        }

        JSONObject response = new JSONObject(builder.toString());

        if (status < 200 || status >= 300 || !response.optBoolean("ok", false)) {
            throw new IllegalStateException(response.optString("error", "请求失败"));
        }

        return response;
    }

    private static String trimTrailingSlash(String value) {
        String text = value == null ? "" : value.trim();

        while (text.endsWith("/")) {
            text = text.substring(0, text.length() - 1);
        }

        return text;
    }

    private static String encode(String value) throws Exception {
        return URLEncoder.encode(value == null ? "" : value, "UTF-8");
    }
}
