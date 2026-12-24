package com.lzx.financemanager.utils;

import com.lzx.financemanager.model.Record;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** 不依赖 Android 组件的金额统计工具；month 沿用 Calendar.MONTH 约定（0 = 一月）。 */
public final class RecordStats {

    private RecordStats() {
    }

    public static double totalByType(List<Record> records, String type) {
        double total = 0;
        if (records == null) {
            return 0;
        }
        for (Record record : records) {
            if (record != null && type.equals(record.getType())) {
                total += record.getAmount();
            }
        }
        return total;
    }

    public static double totalByTypeInMonth(List<Record> records, String type, int year, int month) {
        double total = 0;
        if (records == null) {
            return 0;
        }
        SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        for (Record record : records) {
            if (record == null || !type.equals(record.getType())) {
                continue;
            }
            try {
                Date date = format.parse(record.getDate());
                if (date == null) {
                    continue;
                }
                Calendar calendar = Calendar.getInstance();
                calendar.setTime(date);
                if (calendar.get(Calendar.YEAR) == year && calendar.get(Calendar.MONTH) == month) {
                    total += record.getAmount();
                }
            } catch (ParseException e) {

            }
        }
        return total;
    }
}
