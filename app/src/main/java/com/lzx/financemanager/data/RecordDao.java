package com.lzx.financemanager.data;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import com.lzx.financemanager.model.Record;

import java.util.List;

@Dao
public interface RecordDao {

    @Query("SELECT * FROM records ORDER BY date DESC, id DESC")
    LiveData<List<Record>> observeAll();

    @Query("SELECT COUNT(*) FROM records")
    int count();

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insert(Record record);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertAll(List<Record> records);

    @Update
    void update(Record record);

    @Delete
    void delete(Record record);

    @Query("DELETE FROM records WHERE id = :id")
    void deleteById(int id);

    @Query("DELETE FROM records")
    void deleteAll();
}
