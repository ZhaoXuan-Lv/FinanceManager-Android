package com.lzx.financemanager;

import android.app.Application;
import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;
import androidx.appcompat.app.AppCompatDelegate;

/** 应用入口：初始化全局 Context、恢复主题设置并记录未捕获异常。 */
public class FinanceApplication extends Application {

    private static FinanceApplication instance;
    private static Context appContext;

    @Override
    public void onCreate() {
        super.onCreate();
        instance = this;
        appContext = getApplicationContext();

        applyTheme();

        Thread.setDefaultUncaughtExceptionHandler((thread, throwable) -> {
            Log.e("FinanceManager", "Uncaught Exception", throwable);

            throwable.printStackTrace();

            try {
                Thread.sleep(1000);
            } catch (InterruptedException e) {
                e.printStackTrace();
            }

            android.os.Process.killProcess(android.os.Process.myPid());
            System.exit(1);
        });

        Log.d("FinanceManager", "Application created");
    }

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
