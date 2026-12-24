package com.lzx.financemanager.activity;

import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.os.Bundle;
import android.view.MenuItem;
import android.content.res.ColorStateList;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.appcompat.widget.Toolbar;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentTransaction;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.lzx.financemanager.R;
import com.lzx.financemanager.fragment.HomeFragment;
import com.lzx.financemanager.fragment.AddRecordFragment;
import com.lzx.financemanager.fragment.StatisticsFragment;
import com.lzx.financemanager.fragment.MoreFragment;
import com.lzx.financemanager.fragment.HistoryFragment;

public class MainActivity extends AppCompatActivity {

    private BottomNavigationView bottomNavigationView;
    private Toolbar toolbar;
    private String currentTitle = "个人记账与财务管理"; // 默认标题

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        // 在super.onCreate之前设置主题
        applySavedTheme();

        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        initializeViews();
        setupToolbar();
        setupBottomNavigation();

        if (savedInstanceState == null) {
            navigateToFragment(new HomeFragment(), false);
            // 设置初始标题
            setToolbarTitle("个人记账与财务管理");
        }

        // 初始更新颜色
        updateToolbarColors();
    }

    // 应用保存的主题
    private void applySavedTheme() {
        SharedPreferences prefs = getSharedPreferences("theme_prefs", MODE_PRIVATE);
        int savedTheme = prefs.getInt("theme_mode", AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
        AppCompatDelegate.setDefaultNightMode(savedTheme);
    }

    @Override
    protected void onResume() {
        super.onResume();
        // 确保标题在恢复时正确显示
        setToolbarTitle(currentTitle);
        // 更新Toolbar颜色
        updateToolbarColors();
    }

    @Override
    public void onConfigurationChanged(@NonNull Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        // 当配置变化时（包括主题变化），更新颜色
        updateToolbarColors();
    }

    private void initializeViews() {
        toolbar = findViewById(R.id.toolbar);
        bottomNavigationView = findViewById(R.id.bottom_nav);
    }

    private void setupToolbar() {
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayShowTitleEnabled(true);
        }
    }

    // 更新Toolbar颜色
    private void updateToolbarColors() {
        int nightModeFlags = getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;

        if (nightModeFlags == Configuration.UI_MODE_NIGHT_YES) {
            // 深色模式
            toolbar.setBackgroundColor(ContextCompat.getColor(this, R.color.card_background_dark));
            toolbar.setTitleTextColor(ContextCompat.getColor(this, R.color.text_primary_dark));

            // 确保底部导航也在深色模式下有合适的颜色
            updateBottomNavigationColors(true);
        } else {
            // 浅色模式
            toolbar.setBackgroundColor(ContextCompat.getColor(this, R.color.white));
            toolbar.setTitleTextColor(ContextCompat.getColor(this, R.color.text_primary));

            // 确保底部导航在浅色模式下有合适的颜色
            updateBottomNavigationColors(false);
        }
    }

    // 添加底部导航颜色更新方法
    private void updateBottomNavigationColors(boolean isDarkMode) {
        if (bottomNavigationView != null) {
            if (isDarkMode) {
                // 深色模式下的颜色
                bottomNavigationView.setBackgroundColor(ContextCompat.getColor(this, R.color.card_background_dark));

                // 创建深色模式下的颜色选择器
                int[][] states = new int[][] {
                        new int[] { android.R.attr.state_checked }, // 选中状态
                        new int[] { -android.R.attr.state_checked } // 未选中状态
                };
                int[] colors = new int[] {
                        ContextCompat.getColor(this, R.color.primary), // 选中状态颜色
                        ContextCompat.getColor(this, R.color.gray_light) // 未选中状态颜色
                };
                ColorStateList colorStateList = new ColorStateList(states, colors);

                bottomNavigationView.setItemIconTintList(colorStateList);
                bottomNavigationView.setItemTextColor(colorStateList);
            } else {
                // 浅色模式下的颜色（使用你原来的设置）
                bottomNavigationView.setBackgroundColor(ContextCompat.getColor(this, R.color.white));

                // 使用原来的颜色选择器（从XML中读取）
                bottomNavigationView.setItemIconTintList(ContextCompat.getColorStateList(this, R.color.bottom_nav_color));
                bottomNavigationView.setItemTextColor(ContextCompat.getColorStateList(this, R.color.bottom_nav_color));
            }
        }
    }

    private void setupBottomNavigation() {
        bottomNavigationView.setOnNavigationItemSelectedListener(
                new BottomNavigationView.OnNavigationItemSelectedListener() {
                    @Override
                    public boolean onNavigationItemSelected(@NonNull MenuItem item) {
                        int itemId = item.getItemId();
                        Fragment fragment = null;
                        boolean shouldHideToolbar = false;

                        // 确定目标页面和 Toolbar 状态
                        if (itemId == R.id.nav_home) {
                            fragment = new HomeFragment();
                            shouldHideToolbar = false;
                        } else if (itemId == R.id.nav_history) {
                            fragment = new HistoryFragment();
                            shouldHideToolbar = true;
                        } else if (itemId == R.id.nav_statistics) {
                            fragment = new StatisticsFragment();
                            shouldHideToolbar = true;
                        } else if (itemId == R.id.nav_more) {
                            fragment = new MoreFragment();
                            shouldHideToolbar = false;
                        }

                        if (fragment != null) {
                            // 立即设置 Toolbar 状态，在 Fragment 切换之前
                            if (shouldHideToolbar) {
                                // 强制隐藏 Toolbar
                                if (toolbar != null) {
                                    toolbar.setVisibility(android.view.View.GONE);
                                }
                            } else {
                                // 强制显示 Toolbar
                                if (toolbar != null) {
                                    toolbar.setVisibility(android.view.View.VISIBLE);
                                }
                                // 设置标题
                                if (itemId == R.id.nav_home) {
                                    setToolbarTitle("个人记账与财务管理");
                                } else if (itemId == R.id.nav_more) {
                                    setToolbarTitle("更多");
                                }
                                updateToolbarColors();
                            }

                            // 然后切换 Fragment
                            FragmentTransaction transaction = getSupportFragmentManager().beginTransaction();
                            transaction.setTransition(FragmentTransaction.TRANSIT_NONE);
                            transaction.replace(R.id.fragment_container, fragment);
                            transaction.commitNow();
                            return true;
                        }
                        return false;
                    }
                });
    }

    // 工具栏标题设置方法
    public void setToolbarTitle(String title) {
        currentTitle = title;
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(title);
        }
    }

    // 隐藏 Toolbar 的方法
    public void hideActionBar() {
        if (toolbar != null) {
            toolbar.setVisibility(android.view.View.GONE);
        }
    }

    // 显示 Toolbar 的方法
    public void showActionBar() {
        if (toolbar != null) {
            toolbar.setVisibility(android.view.View.VISIBLE);
            // 恢复当前标题
            setToolbarTitle(currentTitle);
            // 更新颜色
            updateToolbarColors();
        }
    }

    // 设置添加记录页面的标题
    public void setAddRecordTitle() {
        setToolbarTitle("添加记录");
    }

    public void navigateToFragment(Fragment fragment, boolean addToBackStack) {
        FragmentTransaction transaction = getSupportFragmentManager().beginTransaction();
        transaction.replace(R.id.fragment_container, fragment);

        if (addToBackStack) {
            transaction.addToBackStack(null);
        }

        transaction.commit();
    }

    public void notifyHomeFragmentRefresh() {
        Fragment currentFragment = getSupportFragmentManager()
                .findFragmentById(R.id.fragment_container);

        if (currentFragment instanceof HomeFragment) {
            ((HomeFragment) currentFragment).refreshStatistics();
        }
    }

    public void navigateToHome() {
        bottomNavigationView.setSelectedItemId(R.id.nav_home);
        // setSelectedItemId 会触发 onNavigationItemSelected，已经处理了 Toolbar
    }

    public void navigateToHistory() {
        bottomNavigationView.setSelectedItemId(R.id.nav_history);
        // setSelectedItemId 会触发 onNavigationItemSelected，已经处理了 Toolbar
    }

    @Override
    public void onBackPressed() {
        Fragment currentFragment = getSupportFragmentManager()
                .findFragmentById(R.id.fragment_container);

        if (currentFragment instanceof HomeFragment) {
            if (getSupportFragmentManager().getBackStackEntryCount() > 0) {
                getSupportFragmentManager().popBackStack();
            } else {
                super.onBackPressed();
            }
        } else if (currentFragment instanceof AddRecordFragment) {
            if (((AddRecordFragment) currentFragment).isEditMode()) {
                // 编辑页来自历史页：直接回退到上一个历史页，保留列表和搜索状态
                if (!getSupportFragmentManager().popBackStackImmediate()) {
                    navigateToHistory();
                }
            } else {
                // 新增记录返回到首页，navigateToHome 会自动处理 Toolbar
                navigateToHome();
            }
        } else {
            // 如果不是首页，先尝试返回
            if (getSupportFragmentManager().getBackStackEntryCount() > 0) {
                getSupportFragmentManager().popBackStack();
            } else {
                navigateToHome();
            }
        }
    }
}
