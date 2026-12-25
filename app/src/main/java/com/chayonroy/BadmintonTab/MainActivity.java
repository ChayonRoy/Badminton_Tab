package com.chayonroy.BadmintonTab;

import androidx.appcompat.app.AppCompatActivity;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.ToggleButton;

public class MainActivity extends AppCompatActivity {
    Button singles, doubles;
    private ImageView musicToggleIcon;
    private BgmManager bgmManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        InsetsHelper.applySystemBarPadding(findViewById(R.id.mainContent), false);

        bgmManager = BgmManager.get(this);
        singles = findViewById(R.id.Singles);
        doubles = findViewById(R.id.Dounles);
        ToggleButton musicToggle = findViewById(R.id.btnMusicToggle);
        musicToggleIcon = findViewById(R.id.musicToggleIcon);

        musicToggle.setChecked(bgmManager.isMusicEnabled());
        updateMusicIcon();

        musicToggle.setOnCheckedChangeListener((buttonView, isChecked) -> {
            bgmManager.setMusicEnabled(isChecked);
            updateMusicIcon();
        });

        singles.setOnClickListener(view -> {
            Intent intent = new Intent(MainActivity.this, SingleFormActivity.class);
            startActivity(intent);
        });
        doubles.setOnClickListener(view -> {
            Intent intent = new Intent(MainActivity.this, DoublesChoiceActivity.class);
            startActivity(intent);
        });
    }

    private void updateMusicIcon() {
        musicToggleIcon.setImageResource(
                bgmManager.isMusicEnabled() ? R.drawable.ic_music_on : R.drawable.ic_music_off
        );
    }

    @Override
    protected void onResume() {
        super.onResume();
        bgmManager.onNonScoringScreenResumed();
    }

    @Override
    protected void onPause() {
        super.onPause();
        bgmManager.onNonScoringScreenPaused();
    }
}
