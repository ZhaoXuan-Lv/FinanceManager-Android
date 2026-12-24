package com.lzx.financemanager.cloud;

import android.os.Handler;
import android.os.Looper;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.SocketTimeoutException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** 云账号与数据备份 API 客户端；网络请求在后台线程执行，结果回调到主线程。 */
public final class CloudApiClient {
    public static final String BASE_URL = "http://123.206.214.136:8081";

    public interface Callback<T> {
        void onSuccess(T result);

        void onError(String message);
    }

    public static class AuthResult {
        public long userId;
        public String username;
        public String token;
    }

    public static class BackupResult {
        public String payload;
        public String updatedAt;
    }

    private static class ApiException extends Exception {
        final int code;

        ApiException(int code, String message) {
            super(message);
            this.code = code;
        }
    }

    private static final ExecutorService EXECUTOR = Executors.newFixedThreadPool(2);
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final int CONNECT_TIMEOUT_MS = 10000;
    private static final int READ_TIMEOUT_MS = 20000;

    private CloudApiClient() {
    }

    public static void register(String username, String password, Callback<AuthResult> callback) {
        authRequest("/api/finance/auth/register", username, password, callback);
    }

    public static void login(String username, String password, Callback<AuthResult> callback) {
        authRequest("/api/finance/auth/login", username, password, callback);
    }

    private static void authRequest(String path, String username, String password,
                                    Callback<AuthResult> callback) {
        EXECUTOR.execute(() -> {
            try {
                JSONObject body = new JSONObject();
                body.put("username", username);
                body.put("password", password);
                JSONObject data = request("POST", path, body, null);
                if (data == null) {
                    throw new JSONException("missing auth data");
                }
                AuthResult result = new AuthResult();
                result.userId = data.getLong("userId");
                result.username = data.getString("username");
                result.token = data.getString("token");
                deliverSuccess(callback, result);
            } catch (Exception e) {
                deliverError(callback, e);
            }
        });
    }

    /** 退出登录：后台尝试注销 token，不阻塞本地清理。 */
    public static void logout(String token) {
        if (token == null || token.isEmpty()) {
            return;
        }
        EXECUTOR.execute(() -> {
            try {
                request("POST", "/api/finance/auth/logout", null, token);
            } catch (Exception ignored) {

            }
        });
    }

    public static void fetchBackup(String token, Callback<BackupResult> callback) {
        EXECUTOR.execute(() -> {
            try {
                JSONObject data = request("GET", "/api/finance/backup", null, token);
                if (data == null) {
                    deliverSuccess(callback, null);
                    return;
                }
                BackupResult result = new BackupResult();
                result.payload = data.getString("payload");
                result.updatedAt = data.optString("updatedAt", "");
                deliverSuccess(callback, result);
            } catch (Exception e) {
                deliverError(callback, e);
            }
        });
    }

    public static void saveBackup(String token, String payload, Callback<BackupResult> callback) {
        EXECUTOR.execute(() -> {
            try {
                JSONObject body = new JSONObject();
                body.put("payload", payload);
                JSONObject data = request("PUT", "/api/finance/backup", body, token);
                if (data == null) {
                    throw new JSONException("missing backup data");
                }
                BackupResult result = new BackupResult();
                result.payload = data.optString("payload", "");
                result.updatedAt = data.optString("updatedAt", "");
                deliverSuccess(callback, result);
            } catch (Exception e) {
                deliverError(callback, e);
            }
        });
    }

    /** 只删除当前账号的云端备份，不影响账号登录态和本机数据。 */
    public static void clearBackup(String token, Callback<Void> callback) {
        EXECUTOR.execute(() -> {
            try {
                request("DELETE", "/api/finance/backup", null, token);
                deliverSuccess(callback, null);
            } catch (Exception e) {
                deliverError(callback, e);
            }
        });
    }

    private static JSONObject request(String method, String path, JSONObject body, String token)
            throws Exception {
        HttpURLConnection conn = null;
        try {
            conn = (HttpURLConnection) new URL(BASE_URL + path).openConnection();
            conn.setRequestMethod(method);
            conn.setConnectTimeout(CONNECT_TIMEOUT_MS);
            conn.setReadTimeout(READ_TIMEOUT_MS);
            conn.setRequestProperty("Accept", "application/json");
            if (token != null && !token.isEmpty()) {
                conn.setRequestProperty("Authorization", "Bearer " + token);
            }
            if (body != null) {
                conn.setDoOutput(true);
                conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
                byte[] bytes = body.toString().getBytes(StandardCharsets.UTF_8);
                try (OutputStream out = conn.getOutputStream()) {
                    out.write(bytes);
                }
            }
            int status = conn.getResponseCode();
            InputStream stream = status >= 400 ? conn.getErrorStream() : conn.getInputStream();
            String text = readAll(stream);

            JSONObject json;
            try {
                json = text.isEmpty() ? new JSONObject() : new JSONObject(text);
            } catch (JSONException e) {
                throw new ApiException(status, "服务器暂时不可用（HTTP " + status + "）");
            }
            if (status < 200 || status >= 300 || json.optInt("code", -1) != 0) {
                throw new ApiException(json.optInt("code", status),
                        json.optString("message", "请求失败（HTTP " + status + "）"));
            }
            return json.optJSONObject("data");
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
    }

    private static String readAll(InputStream stream) throws IOException {
        if (stream == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line);
            }
        }
        return sb.toString();
    }

    private static String friendlyMessage(Exception e) {
        if (e instanceof ApiException) {
            return e.getMessage();
        }
        if (e instanceof SocketTimeoutException) {
            return "连接超时，请检查网络后重试";
        }
        if (e instanceof IOException) {
            return "网络连接失败，请检查网络后重试";
        }
        if (e instanceof JSONException) {
            return "服务器返回数据格式异常";
        }
        return "请求失败：" + e.getMessage();
    }

    private static <T> void deliverSuccess(Callback<T> callback, T value) {
        MAIN.post(() -> callback.onSuccess(value));
    }

    private static <T> void deliverError(Callback<T> callback, Exception e) {
        String message = friendlyMessage(e);
        MAIN.post(() -> callback.onError(message));
    }
}
