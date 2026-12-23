package com.lzx.financemanager.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;

import com.lzx.financemanager.data.RecordRepository;
import com.lzx.financemanager.model.Record;

import java.util.List;

/**
 * Activity 作用域的共享 ViewModel：首页、明细、统计、更多页面都观察同一份 Room 数据。
 */
public class RecordViewModel extends AndroidViewModel {

    private final RecordRepository repository;
    private final LiveData<List<Record>> records;

    public RecordViewModel(@NonNull Application application) {
        super(application);
        repository = RecordRepository.getInstance(application);
        records = repository.observeAll();
    }

    public LiveData<List<Record>> getRecords() {
        return records;
    }

    public void addRecord(Record record) {
        repository.insert(record);
    }

    public void updateRecord(Record record) {
        repository.update(record);
    }

    public void deleteRecord(int recordId) {
        repository.deleteById(recordId);
    }

    public void importRecords(List<Record> records) {
        repository.replaceAll(records);
    }

    public void clearAllData() {
        repository.deleteAll();
    }
}
