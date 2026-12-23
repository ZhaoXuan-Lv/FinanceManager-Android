package com.lzx.financemanager.model;

import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(tableName = "records", indices = {@Index("date"), @Index("type")})
public class Record {
    @PrimaryKey(autoGenerate = true)
    private int id;
    private String title;
    private double amount;
    private String category;
    private String date;
    private String type; // 收入(income)或支出(expense)

    // 构造函数
    public Record() {}

    public Record(String title, double amount, String category, String date, String type) {
        this.title = title;
        this.amount = amount;
        this.category = category;
        this.date = date;
        this.type = type;
    }

    // Getter 和 Setter 方法
    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public double getAmount() {
        return amount;
    }

    public void setAmount(double amount) {
        this.amount = amount;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getDate() {
        return date;
    }

    public void setDate(String date) {
        this.date = date;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    // 旧版 SharedPreferences 的存储格式，仅用于首次升级时的数据迁移和其单元测试。
    @Override
    public String toString() {
        return id + "|||" + title + "|||" + amount + "|||" + category + "|||" + date + "|||" + type;
    }

    // 从旧版字符串格式解析为 Record 对象（迁移 SharedPreferences 时使用）。
    public static Record fromString(String str) {
        if (str == null || str.isEmpty()) {
            return null;
        }

        String[] parts = str.split("\\|\\|\\|");
        if (parts.length != 6) {
            return null;
        }

        try {
            Record record = new Record();
            record.setId(Integer.parseInt(parts[0]));
            record.setTitle(parts[1]);
            record.setAmount(Double.parseDouble(parts[2]));
            record.setCategory(parts[3]);
            record.setDate(parts[4]);
            record.setType(parts[5]);
            return record;
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }
}
