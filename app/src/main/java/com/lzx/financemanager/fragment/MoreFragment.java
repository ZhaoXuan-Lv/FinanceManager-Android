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

/** 更多页：云备份账号、CSV 导入导出、主题 / 货币设置、帮助与版本信息。 */
public class MoreFragment extends Fragment {

    private MaterialCardView cardExport, cardImport, cardBackup, cardRestore;
    private MaterialCardView cardSettings, cardHelp, cardAbout, cardClear;
    private MaterialCardView cardAccount;
    private TextView tvAccountStatus, tvAccountHint, tvVersion;
    private static final int REQUEST_CODE_IMPORT = 100;
    private static final int REQUEST_CODE_PERMISSION = 101;
    private static final String PREFS_NAME = "theme_prefs";
    private static final String THEME_KEY = "theme_mode";
    private static final String CURRENCY_KEY = "currency_code";

    private RecordViewModel recordViewModel;
    private List<Record> allRecords = new ArrayList<>();
    private boolean cloudBusy = false;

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
        cardBackup = view.findViewById(R.id.card_backup);
        cardRestore = view.findViewById(R.id.card_restore);
        cardSettings = view.findViewById(R.id.card_settings);
        cardHelp = view.findViewById(R.id.card_help);
        cardAbout = view.findViewById(R.id.card_about);
        cardClear = view.findViewById(R.id.card_clear);
    }

    private void setupListeners() {
        cardExport.setOnClickListener(v -> {
            if (checkPermission()) {
                exportData();
            } else {
                requestPermission();
            }
        });
        cardImport.setOnClickListener(v -> {
            if (checkPermission()) {
                importData();
            } else {
                requestPermission();
            }
        });
        cardAccount.setOnClickListener(v -> handleAccountClick());
        cardBackup.setOnClickListener(v -> handleCloudBackup());
        cardRestore.setOnClickListener(v -> handleCloudRestore());
        cardSettings.setOnClickListener(v -> showSettings());
        cardHelp.setOnClickListener(v -> showHelp());
        cardAbout.setOnClickListener(v -> showAboutDialog());
        cardClear.setOnClickListener(v -> clearAllData());
    }

    private void updateAccountUi() {
        if (tvAccountStatus == null) {
            return;
        }
        if (CloudSession.isLoggedIn(requireContext())) {
            tvAccountStatus.setText("已登录：" + CloudSession.getUsername(requireContext()));
            String lastBackup = CloudSession.getLastBackupAt(requireContext());
            tvAccountHint.setText(lastBackup.isEmpty()
                    ? "点击管理账号 · 尚未备份到云端"
                    : "点击管理账号 · 上次备份 " + lastBackup);
        } else {
            tvAccountStatus.setText("未登录");
            tvAccountHint.setText("点击登录或注册，开启全量云备份");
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
                        + " 条记录。\n\n建议先备份到云端，避免之后恢复云端旧备份时，覆盖本机尚未上传的新记录。")
                .setPositiveButton("立即备份", (dialog, which) -> handleCloudBackup())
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
                .setTitle("云备份账号")
                .setMessage("当前登录：" + CloudSession.getUsername(requireContext())
                        + "\n上次备份：" + (last.isEmpty() ? "暂无" : last))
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
        showToast("请先登录云备份账号");
        startActivity(new Intent(requireContext(), LoginActivity.class));
        return false;
    }

    private void setCloudBusy(boolean busy) {
        cloudBusy = busy;
        cardBackup.setEnabled(!busy);
        cardRestore.setEnabled(!busy);
    }

    private void handleCloudBackup() {
        if (cloudBusy || !ensureCloudLogin()) {
            return;
        }
        try {
            final int count = allRecords.size();
            final String payload = BackupPayload.buildJson(requireContext(), allRecords);
            setCloudBusy(true);
            showToast("正在备份 " + count + " 条记录...");
            CloudApiClient.saveBackup(CloudSession.getToken(requireContext()), payload,
                    new CloudApiClient.Callback<CloudApiClient.BackupResult>() {
                        @Override
                        public void onSuccess(CloudApiClient.BackupResult result) {
                            setCloudBusy(false);
                            CloudSession.setLastBackupAt(requireContext(), result.updatedAt);
                            updateAccountUi();
                            showToast("备份成功：共 " + count + " 条记录");
                        }

                        @Override
                        public void onError(String message) {
                            setCloudBusy(false);
                            showToast("备份失败：" + message);
                        }
                    });
        } catch (JSONException e) {
            showToast("生成备份失败：" + e.getMessage());
        }
    }

    private void handleCloudRestore() {
        if (cloudBusy || !ensureCloudLogin()) {
            return;
        }
        setCloudBusy(true);
        showToast("正在读取云端备份...");
        CloudApiClient.fetchBackup(CloudSession.getToken(requireContext()),
                new CloudApiClient.Callback<CloudApiClient.BackupResult>() {
                    @Override
                    public void onSuccess(CloudApiClient.BackupResult result) {
                        setCloudBusy(false);
                        if (result == null || result.payload == null || result.payload.isEmpty()) {
                            showToast("云端还没有备份");
                            return;
                        }
                        try {
                            final List<Record> records = BackupPayload.parseRecords(result.payload);
                            int localCount = allRecords.size();
                            AlertDialog.Builder builder = new AlertDialog.Builder(requireContext(), R.style.DialogTheme)
                                    .setTitle("从云端恢复")
                                    .setMessage("云端备份时间：" + result.updatedAt
                                            + "\n云端记录数：" + records.size()
                                            + "\n本机记录数：" + localCount
                                            + (localCount == 0
                                            ? "\n\n恢复会用云端备份覆盖本机当前数据。"
                                            : "\n\n⚠️ 恢复会覆盖本机全部记录和设置，本机尚未备份的新记录会丢失。\n建议先点「先备份本机」，再决定是否恢复。"))
                                    .setPositiveButton("仍要恢复", (dialog, which) ->
                                            performCloudRestore(result.payload, records, result.updatedAt))
                                    .setNegativeButton("取消", null);
                            if (localCount > 0) {
                                builder.setNeutralButton("先备份本机", (dialog, which) -> handleCloudBackup());
                            }
                            builder.show();
                        } catch (JSONException e) {
                            showToast("云端备份格式异常");
                        }
                    }

                    @Override
                    public void onError(String message) {
                        setCloudBusy(false);
                        showToast("读取备份失败：" + message);
                    }
                });
    }

    private void performCloudRestore(String payload, List<Record> records, String updatedAt) {
        try {
            BackupPayload.applySettings(requireContext(), payload);
            recordViewModel.importRecords(records);
            CloudSession.setLastBackupAt(requireContext(), updatedAt);
            showToast("恢复成功：共 " + records.size() + " 条记录");
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).navigateToHome();
            }
        } catch (JSONException e) {
            showToast("恢复失败：" + e.getMessage());
        }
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
                        "5. 导入导出：更多页支持 CSV 导出 / 导入\n" +
                        "6. 个性化：更多 →「主题与货币」，支持深色模式、7 种货币\n" +
                        "7. 云备份：更多 →「云备份账号」登录 / 注册，再点「备份数据」\n" +
                        "8. 云端恢复：会覆盖本机当前记录和设置；弹窗可「先备份本机」或「仍要恢复」\n" +
                        "9. 清除数据：只清除本机记录与预算，不会删除云端备份\n\n" +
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
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            return ContextCompat.checkSelfPermission(requireContext(),
                    Manifest.permission.WRITE_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED;
        }
        return true;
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
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                showToast("权限已授予");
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
                        "• 登录注册与全量云端备份 / 恢复\n" +
                        "• Room 本地数据库，数据优先保存在本机\n\n" +
                        "FinanceManager 是一款本地优先的个人记账应用：不登录也能正常使用；登录云备份账号后，可将全部记录及预算、主题、货币设置备份到云端，换机时一键恢复。")
                .setPositiveButton("确定", null)
                .setNegativeButton("分享应用", (dialog, which) -> {
                    Intent shareIntent = new Intent(Intent.ACTION_SEND);
                    shareIntent.setType("text/plain");
                    shareIntent.putExtra(Intent.EXTRA_TEXT,
                            "推荐使用这款财务管理应用：https://github.com/ZhaoXuan-Lv/FinanceManager-Android");
                    startActivity(Intent.createChooser(shareIntent, "分享应用"));
                })
                .show();
    }

    private void clearAllData() {
        new AlertDialog.Builder(requireContext(), R.style.DialogTheme)
                .setTitle("清除所有数据")
                .setMessage("⚠️  警告！\n\n" +
                        "这将删除本机的全部记账记录和预算设置，但不会删除云端备份。\n" +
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

                        showToast("所有数据已清除");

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
