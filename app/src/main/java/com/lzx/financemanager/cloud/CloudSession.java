package com.lzx.financemanager.cloud;

import android.content.Context;
import android.content.SharedPreferences;

/** 保存云账号登录态（token、用户名、用户 ID），不保存密码。 */
public final class CloudSession {
    private static final String PREFS_NAME = "cloud_session";
    private static final String KEY_TOKEN = "token";
    private static final String KEY_USERNAME = "username";
    private static final String KEY_USER_ID = "user_id";
    private static final String KEY_LAST_BACKUP = "last_backup_at";
    private static final String KEY_PENDING_BACKUP_REMINDER = "pending_backup_reminder";

    private CloudSession() {
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public static boolean isLoggedIn(Context context) {
        return !getToken(context).isEmpty();
    }

    public static String getToken(Context context) {
        return prefs(context).getString(KEY_TOKEN, "");
    }

    public static String getUsername(Context context) {
        return prefs(context).getString(KEY_USERNAME, "");
    }

    public static long getUserId(Context context) {
        return prefs(context).getLong(KEY_USER_ID, 0L);
    }

    public static void save(Context context, long userId, String username, String token) {
        prefs(context).edit()
                .putLong(KEY_USER_ID, userId)
                .putString(KEY_USERNAME, username)
                .putString(KEY_TOKEN, token)
                .apply();
    }

    public static String getLastBackupAt(Context context) {
        return prefs(context).getString(KEY_LAST_BACKUP, "");
    }

    public static void setLastBackupAt(Context context, String time) {
        prefs(context).edit().putString(KEY_LAST_BACKUP, time == null ? "" : time).apply();
    }

    /** 登录成功后设置一次性提醒：回到“更多”页时询问是否先备份本机数据。 */
    public static void requestBackupReminder(Context context) {
        prefs(context).edit().putBoolean(KEY_PENDING_BACKUP_REMINDER, true).apply();
    }

    public static boolean consumeBackupReminder(Context context) {
        SharedPreferences prefs = prefs(context);
        boolean pending = prefs.getBoolean(KEY_PENDING_BACKUP_REMINDER, false);
        if (pending) {
            prefs.edit().putBoolean(KEY_PENDING_BACKUP_REMINDER, false).apply();
        }
        return pending;
    }

    public static void clear(Context context) {
        prefs(context).edit().clear().apply();
    }
}
