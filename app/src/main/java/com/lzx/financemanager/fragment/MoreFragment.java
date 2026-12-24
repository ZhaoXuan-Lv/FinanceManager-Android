package com.lzx.financemanager.fragment;

import android.Manifest;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import com.lzx.financemanager.activity.MainActivity;
import com.lzx.financemanager.activity.LoginActivity;
import com.google.android.material.card.MaterialCardView;
import com.lzx.financemanager.R;
import com.lzx.financemanager.cloud.BackupPayload;
import com.lzx.financemanager.cloud.CloudApiClient;
import com.lzx.financemanager.cloud.CloudSession;
import com.lzx.financemanager.model.Record;
import com.lzx.financemanager.viewmodel.RecordViewModel;
import org.json.JSONException;

import java.io.*;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** 更多页：账号管理、云同步、本地 CSV 导入导出、主题 / 货币设置、帮助与版本信息。 */
public class MoreFragment extends Fragment {

    private MaterialCardView cardExport, cardImport, cardSync;
    private MaterialCardView cardSettings, cardHelp, cardAbout, cardClear, cardClearCloud;
    private MaterialCardView cardAccount;
    private TextView tvAccountStatus, tvAccountHint, tvVersion;
    private static final int REQUEST_CODE_IMPORT = 100;
    private static final int REQUEST_CODE_PERMISSION = 101;
    private static final int PENDING_ACTION_NONE = 0;
    private static final int PENDING_ACTION_EXPORT = 1;
    private static final int PENDING_ACTION_IMPORT = 2;
    private static final String PREFS_NAME = "theme_prefs";
    private static final String THEME_KEY = "theme_mode";
    private static final String CURRENCY_KEY = "currency_code";

    private RecordViewModel recordViewModel;
    private List<Record> allRecords = new ArrayList<>();
    private boolean cloudBusy = false;
    private int pendingStorageAction = PENDING_ACTION_NONE;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_more, container, false);

        recordViewModel = new ViewModelProvider(requireActivity()).get(RecordViewModel.class);
        initViews(view);
        setupListeners();

        return view;
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        recordViewModel.getRecords().observe(getViewLifecycleOwner(), records -> {
            allRecords = records == null ? new ArrayList<>() : new ArrayList<>(records);
        });
        if (tvVersion != null) {
            tvVersion.setText("版本 " + getVersionName());
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        updateAccountUi();
        maybeShowBackupReminderAfterLogin();
    }

    private void initViews(View view) {
        cardAccount = view.findViewById(R.id.card_account);
        tvAccountStatus = view.findViewById(R.id.tv_account_status);
        tvAccountHint = view.findViewById(R.id.tv_account_hint);
        tvVersion = view.findViewById(R.id.tv_version);
        cardExport = view.findViewById(R.id.card_export);
        cardImport = view.findViewById(R.id.card_import);
        cardSync = view.findViewById(R.id.card_sync);
        cardSettings = view.findViewById(R.id.card_settings);
        cardHelp = view.findViewById(R.id.card_help);
        cardAbout = view.findViewById(R.id.card_about);
        cardClear = view.findViewById(R.id.card_clear);
        cardClearCloud = view.findViewById(R.id.card_clear_cloud);
    }

    private void setupListeners() {
        cardExport.setOnClickListener(v -> {
            if (checkPermission()) {
                exportData();
            } else {
                pendingStorageAction = PENDING_ACTION_EXPORT;
                requestPermission();
            }
        });
        cardImport.setOnClickListener(v -> {
            if (checkPermission()) {
                importData();
            } else {
                pendingStorageAction = PENDING_ACTION_IMPORT;
                requestPermission();
            }
        });
        cardAccount.setOnClickListener(v -> handleAccountClick());
        cardSync.setOnClickListener(v -> syncCloudData());
        cardSettings.setOnClickListener(v -> showSettings());
        cardHelp.setOnClickListener(v -> showHelp());
        cardAbout.setOnClickListener(v -> showAboutDialog());
        cardClear.setOnClickListener(v -> clearLocalData());
        cardClearCloud.setOnClickListener(v -> clearCloudData());
    }

    private void updateAccountUi() {
        if (tvAccountStatus == null) {
            return;
        }
        if (CloudSession.isLoggedIn(requireContext())) {
            tvAccountStatus.setText("已登录：" + CloudSession.getUsername(requireContext()));
            String lastBackup = CloudSession.getLastBackupAt(requireContext());
            tvAccountHint.setText(lastBackup.isEmpty()
                    ? "点击管理账号 · 尚未同步到云端"
                    : "点击管理账号 · 上次同步 " + lastBackup);
        } else {
            tvAccountStatus.setText("未登录");
            tvAccountHint.setText("点击登录或注册，开启云端同步");
        }
    }

    private void maybeShowBackupReminderAfterLogin() {
        if (!CloudSession.isLoggedIn(requireContext())
                || !CloudSession.consumeBackupReminder(requireContext())) {
            return;
        }
        if (allRecords.isEmpty()) {
            return;
        }
        new AlertDialog.Builder(requireContext(), R.style.DialogTheme)
                .setTitle("登录成功")
                .setMessage("本机现有 " + allRecords.size()
                        + " 条记录。\n\n是否现在和云端数据合并？合并后两边都会保留所有记录（相同记录去重，只补不丢）。")
                .setPositiveButton("立即合并", (dialog, which) -> syncCloudData())
                .setNegativeButton("稍后", null)
                .show();
    }

    private void handleAccountClick() {
        if (!CloudSession.isLoggedIn(requireContext())) {
            startActivity(new Intent(requireContext(), LoginActivity.class));
            return;
        }
        String last = CloudSession.getLastBackupAt(requireContext());
        new AlertDialog.Builder(requireContext(), R.style.DialogTheme)
                .setTitle("账号管理")
                .setMessage("当前登录：" + CloudSession.getUsername(requireContext())
                        + "\n上次同步：" + (last.isEmpty() ? "暂无" : last))
                .setPositiveButton("退出登录", (dialog, which) -> logoutCloud())
                .setNegativeButton("取消", null)
                .show();
    }

    private void logoutCloud() {
        String token = CloudSession.getToken(requireContext());
        CloudApiClient.logout(token);
        CloudSession.clear(requireContext());
        updateAccountUi();
        showToast("已退出登录");
    }

    private boolean ensureCloudLogin() {
        if (CloudSession.isLoggedIn(requireContext())) {
            return true;
        }
        showToast("请先登录账号");
        startActivity(new Intent(requireContext(), LoginActivity.class));
        return false;
    }

    private void setCloudBusy(boolean busy) {
        cloudBusy = busy;
        cardSync.setEnabled(!busy);
        cardClearCloud.setEnabled(!busy);
    }

    private void syncCloudData() {
        if (cloudBusy || !ensureCloudLogin()) {
            return;
        }
        try {
            final int beforeCount = allRecords.size();
            final String payload = BackupPayload.buildJson(requireContext(), allRecords);
            setCloudBusy(true);
            showToast("正在云同步...");
            CloudApiClient.saveBackup(CloudSession.getToken(requireContext()), payload,
                    new CloudApiClient.Callback<CloudApiClient.BackupResult>() {
                        @Override
                        public void onSuccess(CloudApiClient.BackupResult result) {
                            setCloudBusy(false);
                            try {
                                List<Record> merged = BackupPayload.parseRecords(result.payload);
                                BackupPayload.applySettings(requireContext(), result.payload);
                                recordViewModel.importRecords(merged);
                                CloudSession.setLastBackupAt(requireContext(), result.updatedAt);
                                updateAccountUi();
                                if (merged.size() > beforeCount) {
                                    showToast("合并完成：共 " + merged.size() + " 条记录，新增 "
                                            + (merged.size() - beforeCount) + " 条");
                                } else {
                                    showToast("已同步：云端与本机共 " + merged.size() + " 条记录");
                                }
                            } catch (JSONException e) {
                                CloudSession.setLastBackupAt(requireContext(), result.updatedAt);
                                updateAccountUi();
                                showToast("上传成功，但合并本机数据失败：" + e.getMessage());
                            }
                        }

                        @Override
                        public void onError(String message) {
                            setCloudBusy(false);
                            showToast("合并失败：" + message);
                        }
                    });
        } catch (JSONException e) {
            showToast("生成同步数据失败：" + e.getMessage());
        }
    }

    private void clearCloudData() {
        if (cloudBusy || !ensureCloudLogin()) {
            return;
        }
        new AlertDialog.Builder(requireContext(), R.style.DialogTheme)
                .setTitle("清除云端数据")
                .setMessage("⚠️ 这会删除当前账号的云端备份数据，不会删除本机记录，也不会注销账号。\n\n确定要清除云端数据吗？")
                .setPositiveButton("确认清除", (dialog, which) -> {
                    setCloudBusy(true);
                    showToast("正在清除云端数据...");
                    CloudApiClient.clearBackup(CloudSession.getToken(requireContext()),
                            new CloudApiClient.Callback<Void>() {
                                @Override
                                public void onSuccess(Void result) {
                                    setCloudBusy(false);
                                    CloudSession.setLastBackupAt(requireContext(), "");
                                    updateAccountUi();
                                    showToast("云端数据已清除，本机数据不受影响");
                                }

                                @Override
                                public void onError(String message) {
                                    setCloudBusy(false);
                                    showToast("清除云端数据失败：" + message);
                                }
                            });
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void showSettings() {
        new AlertDialog.Builder(requireContext(), R.style.DialogTheme)
                .setTitle("设置")
                .setItems(new String[]{"主题设置", "货币单位"}, (dialog, which) -> {
                    switch (which) {
                        case 0:
                            showThemeSettings();
                            break;
                        case 1:
                            showCurrencySettings();
                            break;
                    }
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void showThemeSettings() {
        String[] themes = {"跟随系统", "浅色模式", "深色模式"};
        SharedPreferences prefs = requireContext().getSharedPreferences(PREFS_NAME, 0);
        int currentTheme = prefs.getInt(THEME_KEY, AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);

        int checkedItem = 0;
        if (currentTheme == AppCompatDelegate.MODE_NIGHT_NO) {
            checkedItem = 1;
        } else if (currentTheme == AppCompatDelegate.MODE_NIGHT_YES) {
            checkedItem = 2;
        }

        new AlertDialog.Builder(requireContext(), R.style.DialogTheme)
                .setTitle("选择主题")
                .setSingleChoiceItems(themes, checkedItem, (dialog, which) -> {
                    int selectedMode = AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM;
                    switch (which) {
                        case 0:
                            selectedMode = AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM;
                            break;
                        case 1:
                            selectedMode = AppCompatDelegate.MODE_NIGHT_NO;
                            break;
                        case 2:
                            selectedMode = AppCompatDelegate.MODE_NIGHT_YES;
                            break;
                    }

                    SharedPreferences.Editor editor = prefs.edit();
                    editor.putInt(THEME_KEY, selectedMode);
                    editor.apply();

                    AppCompatDelegate.setDefaultNightMode(selectedMode);

                    if (getActivity() != null) {
                        getActivity().recreate();
                    }

                    dialog.dismiss();
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void showCurrencySettings() {
        String[] currencies = {"人民币 (CNY)", "美元 (USD)", "欧元 (EUR)", "英镑 (GBP)", "日元 (JPY)", "韩元 (KRW)", "港币 (HKD)"};
        final String[] currencyCodes = {"CNY", "USD", "EUR", "GBP", "JPY", "KRW", "HKD"};

        SharedPreferences prefs = requireContext().getSharedPreferences(PREFS_NAME, 0);
        String currentCurrency = prefs.getString(CURRENCY_KEY, "CNY");

        int checkedItem = 0;
        for (int i = 0; i < currencyCodes.length; i++) {
            if (currencyCodes[i].equals(currentCurrency)) {
                checkedItem = i;
                break;
            }
        }

        new AlertDialog.Builder(requireContext(), R.style.DialogTheme)
                .setTitle("选择货币单位")
                .setSingleChoiceItems(currencies, checkedItem, (dialog, which) -> {
                    String selected = currencyCodes[which];
                    SharedPreferences.Editor editor = prefs.edit();
                    editor.putString(CURRENCY_KEY, selected);
                    editor.apply();

                    dialog.dismiss();
                    showToast("货币已设置为: " + currencies[which]);

                })
                .setNegativeButton("取消", null)
                .show();
    }
    private void showHelp() {
        new AlertDialog.Builder(requireContext(), R.style.DialogTheme)
                .setTitle("使用帮助")
                .setMessage("📱 FinanceManager 使用指南\n\n" +
                        "1. 记一笔：首页点「添加支出 / 添加收入」\n" +
                        "2. 看明细：历史页支持搜索、查看详情、编辑和删除\n" +
                        "3. 做分析：统计页按日 / 月 / 年查看分类图表\n" +
                        "4. 管预算：首页「预算管理」设置每月预算\n" +
                        "5. 本地导入导出：更多页支持「本地导出数据」/「本地导入数据」（CSV）\n" +
                        "6. 个性化：更多 →「主题与货币」，支持深色模式、7 种货币\n" +
                        "7. 云同步：把云端与本机记录按 ID 合并，只补缺不删除（同 ID 以本机为准）\n" +
                        "8. 账号管理：登录 / 注册 / 退出登录；登录后提醒是否立即合并；清除云端数据只删云端备份\n" +
                        "9. 清除本地数据：只清除本机记录与预算，不会删除云端备份\n\n" +
                        "有问题可以通过邮件联系开发者。")
                .setPositiveButton("联系开发者", (dialog, which) -> {
                    contactDeveloper();
                })
                .setNegativeButton("关闭", null)
                .show();
    }

    private void contactDeveloper() {
        try {
            Intent emailIntent = new Intent(Intent.ACTION_SENDTO);
            emailIntent.setData(Uri.parse("mailto:1065722574@qq.com"));
            emailIntent.putExtra(Intent.EXTRA_SUBJECT, "财务管理应用问题反馈");
            emailIntent.putExtra(Intent.EXTRA_TEXT,
                    "管理员，您好：\n\n" +
                            "我在使用财务管理应用时遇到了以下问题：\n\n" +
                            "问题描述：\n\n" +
                            "期望结果：\n\n" +
                            "应用版本：" + getVersionName() + "\n" +
                            "设备信息：" + Build.MODEL + "\n" +
                            "安卓版本：" + Build.VERSION.RELEASE + "\n\n" +
                            "期待您的回复！");

            startActivity(Intent.createChooser(emailIntent, "选择邮件应用"));
        } catch (Exception e) {
            showToast("没有找到邮件应用");
        }
    }

    private void exportData() {
        StringBuilder sb = new StringBuilder();
        sb.append("类型,金额,分类,日期,备注\n");

        for (com.lzx.financemanager.model.Record record : allRecords) {

            String title = record.getTitle().contains(",") ?
                    "\"" + record.getTitle() + "\"" : record.getTitle();
            String category = record.getCategory().contains(",") ?
                    "\"" + record.getCategory() + "\"" : record.getCategory();

            sb.append(record.getType()).append(",")
                    .append(record.getAmount()).append(",")
                    .append(category).append(",")
                    .append(record.getDate()).append(",")
                    .append(title).append("\n");
        }

        try {

            String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(new Date());
            String fileName = "finance_data_" + timeStamp + ".csv";

            File exportDir;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {

                exportDir = new File(requireContext().getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS), "Exports");
            } else {

                exportDir = new File(Environment.getExternalStoragePublicDirectory(
                        Environment.DIRECTORY_DOCUMENTS), "FinanceManager/Exports");
            }

            if (!exportDir.exists()) {
                exportDir.mkdirs();
            }

            File file = new File(exportDir, fileName);
            FileOutputStream fos = new FileOutputStream(file);
            fos.write(sb.toString().getBytes("UTF-8"));
            fos.close();

            Uri fileUri = FileProvider.getUriForFile(requireContext(),
                    requireContext().getPackageName() + ".provider", file);

            Intent shareIntent = new Intent(Intent.ACTION_SEND);
            shareIntent.setType("text/csv");
            shareIntent.putExtra(Intent.EXTRA_STREAM, fileUri);
            shareIntent.putExtra(Intent.EXTRA_SUBJECT, "财务数据导出 - " + fileName);
            shareIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);

            startActivity(Intent.createChooser(shareIntent, "导出数据到"));

            showToast("数据已导出到：" + file.getAbsolutePath());

        } catch (Exception e) {
            e.printStackTrace();
            showToast("导出失败：" + e.getMessage());
        }
    }

    private void importData() {
        Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
        intent.setType("*/*");
        intent.addCategory(Intent.CATEGORY_OPENABLE);

        String[] mimeTypes = {"text/*", "application/csv", "application/vnd.ms-excel"};
        intent.putExtra(Intent.EXTRA_MIME_TYPES, mimeTypes);

        try {
            startActivityForResult(
                    Intent.createChooser(intent, "选择CSV文件"),
                    REQUEST_CODE_IMPORT);
        } catch (Exception e) {
            showToast("没有找到文件管理器");
        }
    }

    @Override
    public void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == REQUEST_CODE_IMPORT && data != null && data.getData() != null) {
            Uri uri = data.getData();
            showImportConfirmationDialog(uri);
        }
    }

    private void showImportConfirmationDialog(Uri uri) {
        new AlertDialog.Builder(requireContext(), R.style.DialogTheme)
                .setTitle("导入数据")
                .setMessage("导入数据将覆盖现有所有数据，是否继续？")
                .setPositiveButton("导入", (dialog, which) -> importDataFromUri(uri))
                .setNegativeButton("取消", null)
                .show();
    }

    private void importDataFromUri(Uri uri) {
        try {
            InputStream inputStream = requireContext().getContentResolver().openInputStream(uri);
            BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream));

            String line;
            int importedCount = 0;
            int errorCount = 0;
            List<com.lzx.financemanager.model.Record> importedRecords = new ArrayList<>();

            reader.readLine();

            while ((line = reader.readLine()) != null) {
                try {

                    String[] parts = parseCSVLine(line);
                    if (parts.length >= 5) {
                        com.lzx.financemanager.model.Record record = new com.lzx.financemanager.model.Record();
                        record.setType(parts[0].trim());
                        record.setAmount(Double.parseDouble(parts[1].trim()));
                        record.setCategory(parts[2].trim());
                        record.setDate(parts[3].trim());
                        record.setTitle(parts[4].trim());

                        importedRecords.add(record);
                        importedCount++;
                    }
                } catch (Exception e) {
                    errorCount++;
                }
            }

            reader.close();

            recordViewModel.importRecords(importedRecords);

            showToast("导入完成！成功：" + importedCount + "条，失败：" + errorCount + "条");

        } catch (Exception e) {
            e.printStackTrace();
            showToast("导入失败：" + e.getMessage());
        }
    }

    /** CSV 行解析：按逗号拆分，不处理字段内的逗号和转义引号。 */
    private String[] parseCSVLine(String line) {
        java.util.List<String> result = new java.util.ArrayList<>();
        boolean inQuotes = false;
        StringBuilder field = new StringBuilder();

        for (char c : line.toCharArray()) {
            if (c == '"') {
                inQuotes = !inQuotes;
            } else if (c == ',' && !inQuotes) {
                result.add(field.toString());
                field.setLength(0);
            } else {
                field.append(c);
            }
        }
        result.add(field.toString());

        return result.toArray(new String[0]);
    }

    private boolean checkPermission() {
        // Android 10+ 导出到应用专属目录，导入使用系统文件选择器，都不需要存储权限。
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            return true;
        }
        return ContextCompat.checkSelfPermission(requireContext(),
                Manifest.permission.WRITE_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED;
    }

    private void requestPermission() {
        ActivityCompat.requestPermissions(requireActivity(),
                new String[]{Manifest.permission.WRITE_EXTERNAL_STORAGE},
                REQUEST_CODE_PERMISSION);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_CODE_PERMISSION) {
            int pendingAction = pendingStorageAction;
            pendingStorageAction = PENDING_ACTION_NONE;
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                if (pendingAction == PENDING_ACTION_EXPORT) {
                    exportData();
                } else if (pendingAction == PENDING_ACTION_IMPORT) {
                    importData();
                }
            } else {
                showToast("需要存储权限才能导出导入数据");
            }
        }
    }

    private void showAboutDialog() {
        String version = getVersionName();
        new AlertDialog.Builder(requireContext(), R.style.DialogTheme)
                .setTitle("关于财务管理")
                .setMessage("版本：" + version + "\n\n" +
                        "开发者：吕赵轩\n" +
                        "特别致谢：刘泉灵（原版本合作开发）\n\n" +
                        "功能介绍：\n" +
                        "• 记录收入和支出\n" +
                        "• 预算提醒、分类统计和图表\n" +
                        "• CSV 导入导出、主题与 7 种货币\n" +
                        "• 账号管理与云端同步（按记录 ID 合并）\n" +
                        "• Room 本地数据库，数据优先保存在本机\n\n" +
                        "FinanceManager 是一款本地优先的个人记账应用：不登录也能正常使用；登录账号后，云同步会把本机与云端记录合并，两边独有的记录都保留并写回本机。")
                .setPositiveButton("确定", null)
                .setNegativeButton("分享应用", (dialog, which) -> {
                    Intent shareIntent = new Intent(Intent.ACTION_SEND);
                    shareIntent.setType("text/plain");
                    shareIntent.putExtra(Intent.EXTRA_TEXT,
                            "推荐使用这款财务管理应用：\n"
                                    + "GitHub 仓库：https://github.com/ZhaoXuan-Lv/FinanceManager-Android\n"
                                    + "下载安装：https://github.com/ZhaoXuan-Lv/FinanceManager-Android/releases/latest");
                    startActivity(Intent.createChooser(shareIntent, "分享应用"));
                })
                .show();
    }

    private void clearLocalData() {
        new AlertDialog.Builder(requireContext(), R.style.DialogTheme)
                .setTitle("清除本地数据")
                .setMessage("⚠️ 警告！\n\n" +
                        "这将删除本机的全部记账记录和预算设置，不会影响云端备份。\n" +
                        "确定要继续吗？")
                .setPositiveButton("删除", (dialog, which) -> {
                    try {
                        recordViewModel.clearAllData();

                        if (getContext() != null) {
                            getContext().getSharedPreferences("budget_prefs", android.content.Context.MODE_PRIVATE)
                                    .edit()
                                    .clear()
                                    .apply();
                        }

                        showToast("本地数据已清除");

                        if (getActivity() != null) {

                            if (getActivity() instanceof MainActivity) {
                                ((MainActivity) getActivity()).navigateToHome();
                            } else {
                                getActivity().onBackPressed();
                            }
                        }
                    } catch (Exception e) {
                        e.printStackTrace();
                        showToast("清除失败：" + e.getMessage());
                    }
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void showToast(String message) {
        Toast.makeText(getContext(), message, Toast.LENGTH_SHORT).show();
    }

    private String getVersionName() {
        try {
            String version = requireContext().getPackageManager()
                    .getPackageInfo(requireContext().getPackageName(), 0).versionName;
            return version == null ? "1.1.0" : version;
        } catch (Exception e) {
            return "1.1.0";
        }
    }
}
