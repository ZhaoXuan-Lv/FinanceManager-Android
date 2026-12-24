package com.financemanager.server.service;

import com.financemanager.server.dto.FinanceBackupRequest;
import com.financemanager.server.dto.FinanceBackupResponse;
import com.financemanager.server.entity.FinanceBackup;
import com.financemanager.server.mapper.FinanceBackupMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

@Service
public class FinanceBackupService {
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final FinanceBackupMapper backupMapper;

    public FinanceBackupService(FinanceBackupMapper backupMapper) {
        this.backupMapper = backupMapper;
    }

    public FinanceBackupResponse get(Long userId) {
        FinanceBackup backup = backupMapper.findByUserId(userId);
        if (backup == null) {
            return null;
        }
        return new FinanceBackupResponse(backup.getPayload(), backup.getUpdatedAt().format(TIME_FORMAT));
    }

    @Transactional
    public FinanceBackupResponse save(Long userId, FinanceBackupRequest request) {
        // MySQL 容器是 UTC；直接用北京时间写库，返回给 App 的就是本地时间。
        LocalDateTime now = LocalDateTime.now(ZoneId.of("Asia/Shanghai"));
        backupMapper.upsert(userId, request.payload(), now);
        return get(userId);
    }
}
