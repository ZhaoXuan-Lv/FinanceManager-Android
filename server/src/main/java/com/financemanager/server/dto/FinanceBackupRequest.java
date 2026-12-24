package com.financemanager.server.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record FinanceBackupRequest(
        @NotBlank(message = "备份内容不能为空")
        @Size(max = 2000000, message = "备份数据过大")
        String payload
) {
}
