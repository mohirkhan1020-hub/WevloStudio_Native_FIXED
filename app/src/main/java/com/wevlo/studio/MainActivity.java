package com.wevlo.studio;

import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import com.wevlo.studio.databinding.ActivityMainBinding;
import com.wevlo.studio.ui.fragments.*;
import com.wevlo.studio.utils.WevloPrefs;

public class MainActivity extends AppCompatActivity {
    private ActivityMainBinding b;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        WevloPrefs prefs = new WevloPrefs(this);
        prefs.setDarkTheme(prefs.isDarkTheme());
        super.onCreate(savedInstanceState);

        b = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());

        if (savedInstanceState == null) {
            loadFragment(new DashboardFragment());
        }

        b.bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_home) loadFragment(new DashboardFragment());
            else if (id == R.id.nav_github_ide) loadFragment(new GitHubIdeFragment());
            else if (id == R.id.nav_projects) loadFragment(new WebProjectsFragment());
            else if (id == R.id.nav_tools) loadFragment(new ToolsFragment());
            else if (id == R.id.nav_settings) loadFragment(new SettingsFragment());
            return true;
        });
    }

    public void switchTab(int menuId) {
        b.bottomNav.setSelectedItemId(menuId);
    }

    private void loadFragment(Fragment f) {
        getSupportFragmentManager().beginTransaction().replace(R.id.fragment_container, f).commit();
    }
}
