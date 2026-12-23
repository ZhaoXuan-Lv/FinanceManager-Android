package com.lzx.financemanager.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

import org.junit.Test;

/**
 * 旧版 SharedPreferences 格式的解析测试，升级迁移时依赖这两个静态方法。
 */
public class RecordTest {

    @Test
    public void legacyStringCanBeParsedBackToRecord() {
        Record original = new Record("午饭", 23.5, "餐饮", "2026-12-23", "expense");
        original.setId(7);

        Record parsed = Record.fromString(original.toString());

        assertNotNull(parsed);
        assertEquals(7, parsed.getId());
        assertEquals("午饭", parsed.getTitle());
        assertEquals(23.5, parsed.getAmount(), 0.0001);
        assertEquals("餐饮", parsed.getCategory());
        assertEquals("2026-12-23", parsed.getDate());
        assertEquals("expense", parsed.getType());
    }

    @Test
    public void malformedLegacyStringReturnsNull() {
        assertNull(Record.fromString(null));
        assertNull(Record.fromString(""));
        assertNull(Record.fromString("not-a-valid-record"));
        assertNull(Record.fromString("1|||标题|||不是数字|||分类|||2026-12-23|||expense"));
    }
}
