package com.xiaofanpu.app;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Test;

import static org.junit.Assert.*;

public class CookLogSyncTest {
    @Test public void followsNextCursorAndAcceptsOldWorkers() throws Exception {
        ApiClient client = new ApiClient("", "") {
            @Override JSONObject getCookLogs(int limit, String cursor) throws Exception {
                assertEquals(1000, limit);
                JSONObject page = new JSONObject();
                if (cursor.isEmpty()) {
                    return page.put("logs", new JSONArray().put("new")).put("nextCursor", "next");
                }
                assertEquals("next", cursor);
                return page.put("logs", new JSONArray().put("old"));
            }
        };
        JSONArray logs = client.getAllCookLogs();
        assertEquals(2, logs.length());
        assertEquals("new", logs.get(0));
        assertEquals("old", logs.get(1));
    }

    @Test(expected = IllegalStateException.class)
    public void rejectsRepeatedCursor() throws Exception {
        new ApiClient("", "") {
            @Override JSONObject getCookLogs(int limit, String cursor) throws Exception {
                return new JSONObject().put("logs", new JSONArray()).put("nextCursor", "stuck");
            }
        }.getAllCookLogs();
    }
}
