package com.chayonroy.BadmintonTab;

import androidx.appcompat.app.AppCompatActivity;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import com.airbnb.lottie.LottieAnimationView;

public class GameOver extends AppCompatActivity {

    TextView teamAinfo, teamBinfo, teamApoint, teamBpoint;
    Button newmatch;
    int a, b;
    LottieAnimationView an1, an2;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_game_over);
        InsetsHelper.applySystemBarPadding(findViewById(R.id.gameOverRoot), false);

        View cardTeamA = findViewById(R.id.cardTeamA);
        View cardTeamB = findViewById(R.id.cardTeamB);
        TextView winnerBanner = findViewById(R.id.winnerBanner);
        TextView winnerBadgeA = findViewById(R.id.winnerBadgeA);
        TextView winnerBadgeB = findViewById(R.id.winnerBadgeB);

        teamAinfo = findViewById(R.id.teamAinfo);
        teamBinfo = findViewById(R.id.teamBinfo);
        teamApoint = findViewById(R.id.teamApoint);
        teamBpoint = findViewById(R.id.teamBpoint);
        newmatch = findViewById(R.id.newMatch);
        an1 = findViewById(R.id.animationView3);
        an2 = findViewById(R.id.animationView2);

        Intent i = getIntent();
        String p1a = i.getStringExtra("pla1");
        String p2a = i.getStringExtra("pla2");
        String p1b = i.getStringExtra("plb1");
        String p2b = i.getStringExtra("plb2");

        a = i.getIntExtra("a", 0);
        b = i.getIntExtra("b", 0);

        String nameA = formatTeamName(p1a, p2a, "Player A");
        String nameB = formatTeamName(p1b, p2b, "Player B");

        teamAinfo.setText(nameA);
        teamBinfo.setText(nameB);
        teamApoint.setText(String.valueOf(a));
        teamBpoint.setText(String.valueOf(b));

        int gold = Color.parseColor("#FFD166");

        if (a > b) {
            winnerBanner.setText(R.string.team_a_wins);
            cardTeamA.setBackgroundResource(R.drawable.bg_gameover_winner);
            cardTeamB.setBackgroundResource(R.drawable.bg_gameover_card);
            winnerBadgeA.setVisibility(View.VISIBLE);
            winnerBadgeB.setVisibility(View.INVISIBLE);
            teamApoint.setTextColor(gold);
            an1.setVisibility(View.VISIBLE);
            an1.playAnimation();
            an2.pauseAnimation();
            an2.setVisibility(View.GONE);
        } else if (b > a) {
            winnerBanner.setText(R.string.team_b_wins);
            cardTeamB.setBackgroundResource(R.drawable.bg_gameover_winner);
            cardTeamA.setBackgroundResource(R.drawable.bg_gameover_card);
            winnerBadgeB.setVisibility(View.VISIBLE);
            winnerBadgeA.setVisibility(View.INVISIBLE);
            teamBpoint.setTextColor(gold);
            an2.setVisibility(View.VISIBLE);
            an2.playAnimation();
            an1.pauseAnimation();
            an1.setVisibility(View.GONE);
        } else {
            winnerBanner.setText(R.string.match_draw);
            cardTeamA.setBackgroundResource(R.drawable.bg_gameover_card);
            cardTeamB.setBackgroundResource(R.drawable.bg_gameover_card);
            winnerBadgeA.setVisibility(View.INVISIBLE);
            winnerBadgeB.setVisibility(View.INVISIBLE);
            an1.setVisibility(View.VISIBLE);
            an2.setVisibility(View.VISIBLE);
            an1.playAnimation();
            an2.playAnimation();
        }

        Button shareResult = findViewById(R.id.btnShareResult);
        shareResult.setOnClickListener(view ->
                ShareCardHelper.shareMatchResult(GameOver.this, nameA, nameB, a, b)
        );

        newmatch.setOnClickListener(view -> {
            Intent intent = new Intent(GameOver.this, MainActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(intent);
            finish();
        });
    }

    private String formatTeamName(String player1, String player2, String fallback) {
        String p1 = player1 != null ? player1.trim() : "";
        String p2 = player2 != null ? player2.trim() : "";
        if (!p1.isEmpty() && !p2.isEmpty()) {
            return p1 + " / " + p2;
        }
        if (!p1.isEmpty()) {
            return p1;
        }
        if (!p2.isEmpty()) {
            return p2;
        }
        return fallback;
    }

    @Override
    protected void onResume() {
        super.onResume();
        BgmManager.get(this).onNonScoringScreenResumed();
    }

    @Override
    protected void onPause() {
        super.onPause();
        BgmManager.get(this).onNonScoringScreenPaused();
    }
}
