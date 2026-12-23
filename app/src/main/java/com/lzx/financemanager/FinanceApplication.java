package com.lzx.financemanager;

import android.app.Application;
import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;
import androidx.appcompat.app.AppCompatDelegate;

public class FinanceApplication extends Application {

    private static FinanceApplication instance;
    private static Context appContext;

    @Override
    public void onCreate() {
        super.onCreate();
        instance = this;
        appContext = getApplicationContext();

        // 应用主题设置
        applyTheme();

        // 设置全局异常处理器（可选）
        Thread.setDefaultUncaughtExceptionHandler((thread, throwable) -> {
            Log.e("FinanceManager", "Uncaught Exception", throwable);
            // 打印完整的堆栈跟踪
            throwable.printStackTrace();

            // 等待一下让日志输出完成
            try {
                Thread.sleep(1000);
            } catch (InterruptedException e) {
                e.printStackTrace();
            }

            // 记录崩溃日志，可以在这里上传到服务器或保存到本地
            // 然后结束应用
            android.os.Process.killProcess(android.os.Process.myPid());
            System.exit(1);
        });

        Log.d("FinanceManager", "Application created");
    }

    // 应用保存的主题
    private void applyTheme() {
        SharedPreferences prefs = getSharedPreferences("theme_prefs", MODE_PRIVATE);
        int savedTheme = prefs.getInt("theme_mode", AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
        AppCompatDelegate.setDefaultNightMode(savedTheme);
    }

    public static FinanceApplication getInstance() {
        return instance;
    }

    public static Context getAppContext() {
        return appContext;
    }
}