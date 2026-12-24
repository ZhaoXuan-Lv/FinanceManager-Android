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

/** 主界面：底部导航切换 Fragment，并维护 Toolbar 的标题、配色和显隐。 */
public class MainActivity extends AppCompatActivity {

    private BottomNavigationView bottomNavigationView;
    private Toolbar toolbar;
    private String currentTitle = "个人记账与财务管理";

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

            setToolbarTitle("个人记账与财务管理");
        }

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

        setToolbarTitle(currentTitle);

        updateToolbarColors();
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

    private void updateToolbarColors() {
        int nightModeFlags = getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;

        if (nightModeFlags == Configuration.UI_MODE_NIGHT_YES) {

            toolbar.setBackgroundColor(ContextCompat.getColor(this, R.color.card_background_dark));
            toolbar.setTitleTextColor(ContextCompat.getColor(this, R.color.text_primary_dark));

            updateBottomNavigationColors(true);
        } else {

            toolbar.setBackgroundColor(ContextCompat.getColor(this, R.color.white));
            toolbar.setTitleTextColor(ContextCompat.getColor(this, R.color.text_primary));

            updateBottomNavigationColors(false);
        }
    }

    private void updateBottomNavigationColors(boolean isDarkMode) {
        if (bottomNavigationView != null) {
            if (isDarkMode) {

                bottomNavigationView.setBackgroundColor(ContextCompat.getColor(this, R.color.card_background_dark));

                int[][] states = new int[][] {
                        new int[] { android.R.attr.state_checked },
                        new int[] { -android.R.attr.state_checked }
                };
                int[] colors = new int[] {
                        ContextCompat.getColor(this, R.color.primary),
                        ContextCompat.getColor(this, R.color.gray_light)
                };
                ColorStateList colorStateList = new ColorStateList(states, colors);

                bottomNavigationView.setItemIconTintList(colorStateList);
                bottomNavigationView.setItemTextColor(colorStateList);
            } else {

                bottomNavigationView.setBackgroundColor(ContextCompat.getColor(this, R.color.white));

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

                            if (shouldHideToolbar) {

                                if (toolbar != null) {
                                    toolbar.setVisibility(android.view.View.GONE);
                                }
                            } else {

                                if (toolbar != null) {
                                    toolbar.setVisibility(android.view.View.VISIBLE);
                                }

                                if (itemId == R.id.nav_home) {
                                    setToolbarTitle("个人记账与财务管理");
                                } else if (itemId == R.id.nav_more) {
                                    setToolbarTitle("更多");
                                }
                                updateToolbarColors();
                            }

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
