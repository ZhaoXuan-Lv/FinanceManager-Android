package com.lzx.financemanager.utils;

import android.content.Context;
import android.content.SharedPreferences;
import com.lzx.financemanager.FinanceApplication;

/** 读取主题偏好中的货币代码，负责货币符号和金额格式化。 */
public class CurrencyUtils {
    private static final String PREFS_NAME = "theme_prefs";
    private static final String CURRENCY_KEY = "currency_code";

    public static String getCurrencySymbol() {
        Context context = FinanceApplication.getInstance();
        if (context == null) {
            return "¥";
        }
        
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        String currencyCode = prefs.getString(CURRENCY_KEY, "CNY");
        
        switch (currencyCode) {
            case "USD": return "$";
            case "EUR": return "€";
            case "GBP": return "£";
            case "JPY": return "¥"; // 日元符号与人民币相同
            case "KRW": return "₩";
            case "HKD": return "HK$";
            case "CNY": 
            default: return "¥";
        }
    }

    public static String formatAmount(double amount) {
        return String.format("%s%.2f", getCurrencySymbol(), amount);
    }
    
    public static String formatAmountWithSpace(double amount) {
        return String.format("%s %.2f", getCurrencySymbol(), amount);
    }
}
