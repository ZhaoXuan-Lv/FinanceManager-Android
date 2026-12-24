package com.financemanager.server.mapper;

import com.financemanager.server.entity.FinanceBackup;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;

public interface FinanceBackupMapper {

    @Select("SELECT user_id, payload, updated_at FROM t_finance_backup WHERE user_id = #{userId}")
    FinanceBackup findByUserId(@Param("userId") Long userId);

    @Insert("INSERT INTO t_finance_backup (user_id, payload, updated_at) " +
            "VALUES (#{userId}, #{payload}, #{updatedAt}) " +
            "ON DUPLICATE KEY UPDATE payload = VALUES(payload), updated_at = VALUES(updated_at)")
    int upsert(@Param("userId") Long userId, @Param("payload") String payload,
               @Param("updatedAt") LocalDateTime updatedAt);

    @Delete("DELETE FROM t_finance_backup WHERE user_id = #{userId}")
    int deleteByUserId(@Param("userId") Long userId);
}
