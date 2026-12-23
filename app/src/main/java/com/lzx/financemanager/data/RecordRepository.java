package com.lzx.financemanager.data;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import androidx.lifecycle.LiveData;

import com.lzx.financemanager.model.Record;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * 记录数据的唯一入口。
 *
 * 旧版本把记录保存在 SharedPreferences（finance_records / records）里。
 * 首次创建仓库时会在后台线程把旧记录一次性迁移到 Room；
 * 写入和迁移共用同一个单线程执行器，保证迁移先于新写入完成。
 */
public class RecordRepository {

    private static final String TAG = "RecordRepository";

    private static final String LEGACY_PREFS_NAME = "finance_records";
    private static final String LEGACY_KEY_RECORDS = "records";
    private static final String KEY_MIGRATED_TO_ROOM = "room_migration_done";

    private static volatile RecordRepository instance;

    private final Context appContext;
    private final AppDatabase database;
    private final RecordDao recordDao;
    private final ExecutorService ioExecutor = Executors.newSingleThreadExecutor();

    private RecordRepository(Context context) {
        appContext = context.getApplicationContext();
        database = AppDatabase.getInstance(appContext);
        recordDao = database.recordDao();
        ioExecutor.execute(this::migrateLegacyRecords);
    }

    public static RecordRepository getInstance(Context context) {
        if (instance == null) {
            synchronized (RecordRepository.class) {
                if (instance == null) {
                    instance = new RecordRepository(context.getApplicationContext());
                }
            }
        }
        return instance;
    }

    public LiveData<List<Record>> observeAll() {
        return recordDao.observeAll();
    }

    public void insert(Record record) {
        execute("insert", () -> recordDao.insert(record));
    }

    public void update(Record record) {
        execute("update", () -> recordDao.update(record));
    }

    public void deleteById(int id) {
        execute("deleteById", () -> recordDao.deleteById(id));
    }

    public void deleteAll() {
        execute("deleteAll", recordDao::deleteAll);
    }

    /**
     * 用 CSV 导入的数据整体替换现有记录，删除和插入在同一事务中完成。
     */
    public void replaceAll(List<Record> records) {
        List<Record> snapshot = new ArrayList<>(records);
        execute("replaceAll", () -> database.runInTransaction(() -> {
            recordDao.deleteAll();
            recordDao.insertAll(snapshot);
        }));
    }

    private void migrateLegacyRecords() {
        SharedPreferences prefs = appContext.getSharedPreferences(LEGACY_PREFS_NAME, Context.MODE_PRIVATE);
        if (prefs.getBoolean(KEY_MIGRATED_TO_ROOM, false)) {
            return;
        }

        boolean migrated = false;
        try {
            // 只有在 Room 还是空库时才导入，避免重复迁移产生重复记录。
            if (recordDao.count() == 0) {
                Set<String> stored = prefs.getStringSet(LEGACY_KEY_RECORDS, null);
                if (stored != null) {
                    List<Record> legacyRecords = new ArrayList<>();
                    for (String value : stored) {
                        Record record = Record.fromString(value);
                        if (record != null) {
                            // 保留旧 ID；@Insert(REPLACE) 会把这些 ID 原样写进去。
                            legacyRecords.add(record);
                        }
                    }
                    if (!legacyRecords.isEmpty()) {
                        recordDao.insertAll(legacyRecords);
                        Log.i(TAG, "Migrated " + legacyRecords.size() + " records from SharedPreferences to Room");
                    }
                }
            }
            migrated = true;
        } catch (RuntimeException e) {
            Log.e(TAG, "Failed to migrate legacy records; will retry next launch", e);
        }

        if (migrated) {
            prefs.edit().putBoolean(KEY_MIGRATED_TO_ROOM, true).apply();
        }
    }

    private void execute(String operation, Runnable work) {
        ioExecutor.execute(() -> {
            try {
                work.run();
            } catch (RuntimeException e) {
                Log.e(TAG, operation + " failed", e);
            }
        });
    }
}
