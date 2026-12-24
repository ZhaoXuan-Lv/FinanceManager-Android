package com.lzx.financemanager.activity;

import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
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

/** 主界面：底部导航切换 Fragment，并维护 Toolbar 的标题、配色和显隐。 */
public class MainActivity extends AppCompatActivity {

    private BottomNavigationView bottomNavigationView;
    private Toolbar toolbar;
    private String currentTitle = "记账首页";

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        applySavedTheme();

        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        initializeViews();
        setupToolbar();
        setupBottomNavigation();

        if (savedInstanceState == null) {
            navigateToFragment(new HomeFragment(), false);
            setToolbarTitle("记账首页");
        }

        getSupportFragmentManager().addOnBackStackChangedListener(this::applyToolbarForCurrentFragment);
        applyToolbarForCurrentFragment();
        updateToolbarColors();
    }

    private void applySavedTheme() {
        SharedPreferences prefs = getSharedPreferences("theme_prefs", MODE_PRIVATE);
        int savedTheme = prefs.getInt("theme_mode", AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
        AppCompatDelegate.setDefaultNightMode(savedTheme);
    }

    @Override
    protected void onResume() {
        super.onResume();
        applyToolbarForCurrentFragment();
    }

    @Override
    public void onConfigurationChanged(@NonNull Configuration newConfig) {
        super.onConfigurationChanged(newConfig);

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

    /** 四个主页面共用同一个顶部栏；添加 / 编辑记录页使用自己的返回工具栏。 */
    private void applyToolbarForCurrentFragment() {
        Fragment current = getSupportFragmentManager().findFragmentById(R.id.fragment_container);
        if (current == null || toolbar == null) {
            return;
        }
        if (current instanceof AddRecordFragment) {
            toolbar.setVisibility(View.GONE);
            return;
        }
        toolbar.setVisibility(View.VISIBLE);
        if (current instanceof HistoryFragment) {
            setToolbarTitle("历史记录");
        } else if (current instanceof StatisticsFragment) {
            setToolbarTitle("统计");
        } else if (current instanceof MoreFragment) {
            setToolbarTitle("更多");
        } else {
            setToolbarTitle("记账首页");
        }
        updateToolbarColors();
    }

    private void updateToolbarColors() {
        if (toolbar != null) {
            toolbar.setTitleTextColor(ContextCompat.getColor(this, R.color.text_primary));
        }
        if (bottomNavigationView != null) {
            bottomNavigationView.setBackgroundColor(ContextCompat.getColor(this, R.color.card_background));
            bottomNavigationView.setItemIconTintList(ContextCompat.getColorStateList(this, R.color.bottom_nav_color));
            bottomNavigationView.setItemTextColor(ContextCompat.getColorStateList(this, R.color.bottom_nav_color));
        }
    }

    private void setupBottomNavigation() {
        bottomNavigationView.setOnNavigationItemSelectedListener(
                new BottomNavigationView.OnNavigationItemSelectedListener() {
                    @Override
                    public boolean onNavigationItemSelected(@NonNull MenuItem item) {
                        int itemId = item.getItemId();
                        Fragment fragment;
                        if (itemId == R.id.nav_home) {
                            fragment = new HomeFragment();
                        } else if (itemId == R.id.nav_history) {
                            fragment = new HistoryFragment();
                        } else if (itemId == R.id.nav_statistics) {
                            fragment = new StatisticsFragment();
                        } else if (itemId == R.id.nav_more) {
                            fragment = new MoreFragment();
                        } else {
                            return false;
                        }

                        FragmentTransaction transaction = getSupportFragmentManager().beginTransaction();
                        transaction.setTransition(FragmentTransaction.TRANSIT_NONE);
                        transaction.replace(R.id.fragment_container, fragment);
                        transaction.commitNow();
                        applyToolbarForCurrentFragment();
                        return true;
                    }
                });
    }

    public void setToolbarTitle(String title) {
        currentTitle = title;
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(title);
        }
    }

    public void hideActionBar() {
        if (toolbar != null) {
            toolbar.setVisibility(android.view.View.GONE);
        }
    }

    public void showActionBar() {
        if (toolbar != null) {
            toolbar.setVisibility(android.view.View.VISIBLE);

            setToolbarTitle(currentTitle);

            updateToolbarColors();
        }
    }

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

    }

    public void navigateToHistory() {
        bottomNavigationView.setSelectedItemId(R.id.nav_history);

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

                if (!getSupportFragmentManager().popBackStackImmediate()) {
                    navigateToHistory();
                }
            } else {

                navigateToHome();
            }
        } else {

            if (getSupportFragmentManager().getBackStackEntryCount() > 0) {
                getSupportFragmentManager().popBackStack();
            } else {
                navigateToHome();
            }
        }
    }
}
