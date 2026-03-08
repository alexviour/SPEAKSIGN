package com.example.speaksign;

import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import com.google.android.material.bottomnavigation.BottomNavigationView;

public class MainActivity extends AppCompatActivity {

    private BottomNavigationView bottomNav;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        bottomNav = findViewById(R.id.bottom_navigation);
        bottomNav.setOnItemSelectedListener(item -> {
            Fragment selectedFragment = null;
            int itemId = item.getItemId();
            if (itemId == R.id.navigation_home) {
                selectedFragment = new HomeFragment();
            } else if (itemId == R.id.navigation_practice) {
                selectedFragment = new GestureToTextFragment();
            } else if (itemId == R.id.navigation_tutorials) {
                selectedFragment = new TutorialsFragment();
            }
            
            if (selectedFragment != null) {
                loadFragment(selectedFragment);
            }
            return true;
        });

        if (savedInstanceState == null) {
            loadFragment(new HomeFragment());
        }
    }

    public void loadFragment(Fragment fragment) {
        getSupportFragmentManager().beginTransaction()
                .replace(R.id.fragment_container, fragment)
                .commit();
        
        // Update Bottom Nav selection if needed
        if (fragment instanceof HomeFragment) {
            bottomNav.getMenu().findItem(R.id.navigation_home).setChecked(true);
        } else if (fragment instanceof GestureToTextFragment) {
            bottomNav.getMenu().findItem(R.id.navigation_practice).setChecked(true);
        } else if (fragment instanceof TutorialsFragment) {
            bottomNav.getMenu().findItem(R.id.navigation_tutorials).setChecked(true);
        }
    }
}