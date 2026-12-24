package com.lzx.financemanager.cloud;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.appcompat.app.AppCompatDelegate;

import com.lzx.financemanager.model.Record;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * 全量备份 payload：所有记账记录 + 月度预算 + 主题 + 货币设置。
 * version=1。
 */
public final class BackupPayload {
    private static final int VERSION = 1;
    private static final String PREFS_BUDGET = "budget_prefs";
    private static final String KEY_MONTHLY_BUDGET = "monthly_budget";
    private static final String PREFS_THEME = "theme_prefs";
    private static final String KEY_THEME_MODE = "theme_mode";
    private static final String KEY_CURRENCY = "currency_code";

    private BackupPayload() {
    }

    public static String buildJson(Context context, List<Record> records) throws JSONException {
        SharedPreferences budgetPrefs = context.getApplicationContext()
                .getSharedPreferences(PREFS_BUDGET, Context.MODE_PRIVATE);
        SharedPreferences themePrefs = context.getApplicationContext()
                .getSharedPreferences(PREFS_THEME, Context.MODE_PRIVATE);

        JSONObject root = new JSONObject();
        root.put("version", VERSION);

        JSONArray array = new JSONArray();
        for (Record record : records) {
            JSONObject item = new JSONObject();
            item.put("id", record.getId());
            item.put("title", record.getTitle() == null ? "" : record.getTitle());
            item.put("amount", record.getAmount());
            item.put("category", record.getCategory() == null ? "" : record.getCategory());
            item.put("date", record.getDate() == null ? "" : record.getDate());
            item.put("type", record.getType() == null ? "" : record.getType());
            array.put(item);
        }
        root.put("records", array);

        JSONObject settings = new JSONObject();
        settings.put("monthlyBudget", budgetPrefs.getFloat(KEY_MONTHLY_BUDGET, 0f));
        settings.put("themeMode", themePrefs.getInt(KEY_THEME_MODE,
                AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM));
        settings.put("currencyCode", themePrefs.getString(KEY_CURRENCY, "CNY"));
        root.put("settings", settings);

        return root.toString();
    }

    public static List<Record> parseRecords(String payload) throws JSONException {
        JSONObject root = new JSONObject(payload);
        int version = root.optInt("version", 0);
        if (version != VERSION) {
            throw new JSONException("不支持的备份版本：" + version);
        }
        JSONArray array = root.optJSONArray("records");
        List<Record> records = new ArrayList<>();
        if (array != null) {
            for (int i = 0; i < array.length(); i++) {
                JSONObject item = array.getJSONObject(i);
                Record record = new Record(
                        item.optString("title", ""),
                        item.optDouble("amount", 0.0),
                        item.optString("category", ""),
                        item.optString("date", ""),
                        item.optString("type", "expense")
                );
                record.setId(item.optInt("id", 0));
                records.add(record);
            }
        }
        return records;
    }

    public static void applySettings(Context context, String payload) throws JSONException {
        JSONObject root = new JSONObject(payload);
        JSONObject settings = root.optJSONObject("settings");
        if (settings == null) {
            return;
        }

        SharedPreferences budgetPrefs = context.getApplicationContext()
                .getSharedPreferences(PREFS_BUDGET, Context.MODE_PRIVATE);
        budgetPrefs.edit().putFloat(KEY_MONTHLY_BUDGET,
                (float) settings.optDouble("monthlyBudget", 0.0)).apply();

        SharedPreferences themePrefs = context.getApplicationContext()
                .getSharedPreferences(PREFS_THEME, Context.MODE_PRIVATE);
        int themeMode = settings.optInt("themeMode", AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
        String currency = settings.optString("currencyCode", "CNY");
        themePrefs.edit()
                .putInt(KEY_THEME_MODE, themeMode)
                .putString(KEY_CURRENCY, currency)
                .apply();

        AppCompatDelegate.setDefaultNightMode(themeMode);
    }
}
