package com.lzx.financemanager.utils;

import android.util.Log;
import java.io.PrintWriter;
import java.io.StringWriter;

public class DebugLogger {
    private static final String TAG = "FinanceDebug";

    public static void log(String message) {
        Log.d(TAG, message);
        System.out.println("[FinanceDebug] " + message);
    }

    public static void logError(String message, Throwable throwable) {
        Log.e(TAG, message, throwable);
        System.err.println("[FinanceDebug] " + message);

        if (throwable != null) {
            StringWriter sw = new StringWriter();
            PrintWriter pw = new PrintWriter(sw);
            throwable.printStackTrace(pw);
            System.err.println(sw.toString());
        }
    }
}
