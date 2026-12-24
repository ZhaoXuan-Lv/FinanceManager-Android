package com.financemanager.server.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.financemanager.server.common.BusinessException;
import com.financemanager.server.dto.FinanceBackupRequest;
import com.financemanager.server.dto.FinanceBackupResponse;
import com.financemanager.server.entity.FinanceBackup;
import com.financemanager.server.mapper.FinanceBackupMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class FinanceBackupService {
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final FinanceBackupMapper backupMapper;
    private final ObjectMapper objectMapper = new ObjectMapper();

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
        FinanceBackup existing = backupMapper.findByUserId(userId);
        String payload = existing == null
                ? request.payload()
                : mergePayloads(existing.getPayload(), request.payload());
        backupMapper.upsert(userId, payload, now);
        return new FinanceBackupResponse(payload, now.format(TIME_FORMAT));
    }

    @Transactional
    public void delete(Long userId) {
        backupMapper.deleteByUserId(userId);
    }

    /**
     * 合并云端已有记录和本次上传记录：同一个 id 以本次上传为准，旧备份独有的 id 保留，
     * 本次上传独有的 id 追加；没有有效 id 的记录按内容去重。其他 settings 以本次上传为准，
     * 但 monthlyBudget 为 0（未设置）时保留云端已有的正预算，避免新设备空预算冲掉旧预算。
     */
    private String mergePayloads(String existingPayload, String incomingPayload) {
        try {
            JsonNode existingRoot = objectMapper.readTree(existingPayload);
            JsonNode incomingRoot = objectMapper.readTree(incomingPayload);
            if (!existingRoot.isObject() || !incomingRoot.isObject()) {
                throw new IllegalArgumentException("backup root must be an object");
            }
            Map<String, JsonNode> records = new LinkedHashMap<>();
            collectRecords(existingRoot.get("records"), records);
            collectRecords(incomingRoot.get("records"), records);
            ObjectNode mergedRoot = (ObjectNode) incomingRoot;
            ArrayNode mergedRecords = objectMapper.createArrayNode();
            for (JsonNode record : records.values()) {
                mergedRecords.add(record);
            }
            mergedRoot.set("records", mergedRecords);
            JsonNode incomingSettings = mergedRoot.get("settings");
            JsonNode existingSettings = existingRoot.get("settings");
            if (incomingSettings instanceof ObjectNode && existingSettings instanceof ObjectNode) {
                double incomingBudget = incomingSettings.path("monthlyBudget").asDouble(0);
                double existingBudget = existingSettings.path("monthlyBudget").asDouble(0);
                if (incomingBudget <= 0 && existingBudget > 0) {
                    ((ObjectNode) incomingSettings).set("monthlyBudget",
                            existingSettings.get("monthlyBudget"));
                }
            }
            return objectMapper.writeValueAsString(mergedRoot);
        } catch (Exception e) {
            throw new BusinessException(500, "备份数据格式异常，未覆盖现有备份");
        }
    }

    private void collectRecords(JsonNode records, Map<String, JsonNode> target) {
        if (records == null || !records.isArray()) {
            return;
        }
        for (JsonNode record : records) {
            if (record.isObject()) {
                target.put(recordKey(record), record);
            }
        }
    }

    private String recordKey(JsonNode record) {
        JsonNode id = record.get("id");
        if (id != null && id.asLong() > 0) {
            return "id:" + id.asLong();
        }
        return "content:" + record.path("title").asText("") + "\u001f"
                + record.path("amount").asText("") + "\u001f"
                + record.path("category").asText("") + "\u001f"
                + record.path("date").asText("") + "\u001f"
                + record.path("type").asText("");
    }
}
