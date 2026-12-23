package com.lzx.financemanager.utils;

import static org.junit.Assert.assertEquals;

import com.lzx.financemanager.model.Record;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class RecordStatsTest {

    private static Record record(String type, double amount, String date) {
        return new Record("测试", amount, "其他", date, type);
    }

    @Test
    public void totalByTypeSumsOnlyMatchingType() {
        List<Record> records = Arrays.asList(
                record("income", 100.0, "2026-12-01"),
                record("expense", 30.5, "2026-12-01"),
                record("expense", 9.5, "2026-12-02"),
                record("income", 0.0, "2026-12-02")
        );

        assertEquals(100.0, RecordStats.totalByType(records, "income"), 0.0001);
        assertEquals(40.0, RecordStats.totalByType(records, "expense"), 0.0001);
        assertEquals(0.0, RecordStats.totalByType(null, "income"), 0.0001);
        assertEquals(0.0, RecordStats.totalByType(Collections.emptyList(), "income"), 0.0001);
    }

    @Test
    public void totalByTypeInMonthFiltersByYearAndMonth() {
        List<Record> records = Arrays.asList(
                record("expense", 10.0, "2026-12-01"),
                record("expense", 20.0, "2026-12-31"),
                record("expense", 5.0, "2026-11-30"),
                record("income", 99.0, "2026-12-15"),
                record("expense", 7.0, "2025-12-15"),
                record("expense", 1.0, "not-a-date")
        );

        // 与 Calendar.MONTH 一致：11 = 十二月。
        assertEquals(30.0, RecordStats.totalByTypeInMonth(records, "expense", 2026, 11), 0.0001);
        assertEquals(99.0, RecordStats.totalByTypeInMonth(records, "income", 2026, 11), 0.0001);
        assertEquals(5.0, RecordStats.totalByTypeInMonth(records, "expense", 2026, 10), 0.0001);
        assertEquals(0.0, RecordStats.totalByTypeInMonth(records, "expense", 2024, 11), 0.0001);
    }
}
