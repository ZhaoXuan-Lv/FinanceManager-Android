package com.lzx.financemanager.activity;

import android.os.Bundle;
import android.text.method.HideReturnsTransformationMethod;
import android.text.method.PasswordTransformationMethod;
import android.view.View;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.lzx.financemanager.R;
import com.lzx.financemanager.cloud.CloudApiClient;
import com.lzx.financemanager.cloud.CloudSession;

import java.util.regex.Pattern;

/** 云备份账号页：同一页面切换登录 / 注册，成功后保存登录态并返回。 */
public class LoginActivity extends AppCompatActivity {
    private static final Pattern USERNAME_PATTERN = Pattern.compile("^[a-zA-Z0-9_]+$");

    private EditText etUsername;
    private EditText etPassword;
    private MaterialButton btnAction;
    private CheckBox cbShowPassword;
    private TextView tvToggle;
    private TextView tvError;
    private ProgressBar progress;

    private boolean registerMode = false;
    private boolean busy = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        etUsername = findViewById(R.id.et_username);
        etPassword = findViewById(R.id.et_password);
        btnAction = findViewById(R.id.btn_login);
        cbShowPassword = findViewById(R.id.cb_show_password);
        tvToggle = findViewById(R.id.tv_toggle_mode);
        tvError = findViewById(R.id.tv_error);
        progress = findViewById(R.id.progress_login);

        findViewById(R.id.tv_back).setOnClickListener(v -> finish());
        btnAction.setOnClickListener(v -> submit());
        cbShowPassword.setOnCheckedChangeListener((buttonView, isChecked) -> {
            etPassword.setTransformationMethod(isChecked
                    ? HideReturnsTransformationMethod.getInstance()
                    : PasswordTransformationMethod.getInstance());
            etPassword.setSelection(etPassword.getText().length());
        });
        tvToggle.setOnClickListener(v -> {
            if (busy) {
                return;
            }
            registerMode = !registerMode;
            updateModeUi();
        });
        updateModeUi();
    }

    private void updateModeUi() {
        btnAction.setText(registerMode ? "注册并登录" : "登录");
        tvToggle.setText(registerMode ? "已有账号？去登录" : "还没有账号？去注册");
        tvError.setVisibility(View.GONE);
    }

    private void submit() {
        if (busy) {
            return;
        }
        String username = etUsername.getText().toString().trim();
        String password = etPassword.getText().toString();

        if (username.length() < 3 || username.length() > 20
                || !USERNAME_PATTERN.matcher(username).matches()) {
            showError("用户名需为 3-20 位字母、数字或下划线");
            return;
        }
        if (password.length() < 6 || password.length() > 32) {
            showError("密码长度应为 6-32 位");
            return;
        }

        setBusy(true);
        tvError.setVisibility(View.GONE);

        CloudApiClient.Callback<CloudApiClient.AuthResult> callback =
                new CloudApiClient.Callback<CloudApiClient.AuthResult>() {
                    @Override
                    public void onSuccess(CloudApiClient.AuthResult result) {
                        setBusy(false);
                        CloudSession.save(LoginActivity.this, result.userId,
                                result.username, result.token);
                        CloudSession.requestBackupReminder(LoginActivity.this);
                        Toast.makeText(LoginActivity.this,
                                (registerMode ? "注册成功：" : "登录成功：")
                                        + result.username,
                                Toast.LENGTH_SHORT).show();
                        setResult(RESULT_OK);
                        finish();
                    }

                    @Override
                    public void onError(String message) {
                        setBusy(false);
                        showError(message);
                    }
                };

        if (registerMode) {
            CloudApiClient.register(username, password, callback);
        } else {
            CloudApiClient.login(username, password, callback);
        }
    }

    private void setBusy(boolean value) {
        busy = value;
        btnAction.setEnabled(!value);
        etUsername.setEnabled(!value);
        etPassword.setEnabled(!value);
        cbShowPassword.setEnabled(!value);
        tvToggle.setEnabled(!value);
        progress.setVisibility(value ? View.VISIBLE : View.GONE);
    }

    private void showError(String message) {
        tvError.setText(message);
        tvError.setVisibility(View.VISIBLE);
    }
}
