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
 * 记录数据仓库：Room 读写统一走单线程执行器；旧 SharedPreferences 记录只在空库时迁移一次。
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

    /** CSV 导入：在同一事务里清空现有记录再写入新列表。 */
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

            if (recordDao.count() == 0) {
                Set<String> stored = prefs.getStringSet(LEGACY_KEY_RECORDS, null);
                if (stored != null) {
                    List<Record> legacyRecords = new ArrayList<>();
                    for (String value : stored) {
                        Record record = Record.fromString(value);
                        if (record != null) {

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
