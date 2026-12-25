package com.chayonroy.BadmintonTab;

import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.TextView;
import android.widget.ToggleButton;

import com.airbnb.lottie.LottieAnimationView;

public class InternationalDoublesActivity extends AppCompatActivity {
    
    Button pointa, pointb, undoa, undob, sound_play, game_over;
    ToggleButton sideout;
    LottieAnimationView button_bg;

    TextView ascore, bscore, acenter, bcenter;
    TextView aplayer1, aplayer2, bplayer1, bplayer2, teamA, teamB;

    int count_a = 0, count_b = 0, clr_count_A = 0, clr_count_B = 0;
    int count_voice_A = 1, count_voice_B = 1;
    int play_sound_code = 1;
    int plinfo_team_A = 0, plinfo_team_B = 0;

    String pl1a, pl2a, pl1b, pl2b;
    CardView alft, aright, blft, bright;

    private SoundManager soundManager;
    private CourtSideHelper courtSideHelper;
    private MatchExitHelper exitHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_international_doubles);
        InsetsHelper.applySystemBarPadding(findViewById(R.id.intlDoublesRoot), false);

        soundManager = new SoundManager(this);

        pointa = findViewById(R.id.point_a);
        undoa = findViewById(R.id.undo_a);
        pointb = findViewById(R.id.point_b);
        undob = findViewById(R.id.undo_b);
        sideout = findViewById(R.id.side_out);
        sound_play = findViewById(R.id.sound_play);
        game_over = findViewById(R.id.button3);
        button_bg = findViewById(R.id.voice_play_bg);

        courtSideHelper = new CourtSideHelper(
                this,
                findViewById(R.id.intlDoublesRoot),
                findViewById(R.id.courtContainer),
                sideout,
                findViewById(R.id.btn_auto_rotate)
        );
        exitHelper = new MatchExitHelper(this);

        ascore = findViewById(R.id.ascore);
        bscore = findViewById(R.id.BScore);
        acenter = findViewById(R.id.ascorecen);
        bcenter = findViewById(R.id.bscorecen);

        teamA = findViewById(R.id.TeamA);
        teamB = findViewById(R.id.TeamB);

        aplayer1 = findViewById(R.id.a_player_1);
        aplayer2 = findViewById(R.id.a_player_2);
        bplayer1 = findViewById(R.id.b_player_1);
        bplayer2 = findViewById(R.id.b_player_2);
        alft = findViewById(R.id.a_lft_crt);
        aright = findViewById(R.id.a_rit_crt);
        blft = findViewById(R.id.b_lft_crt);
        bright = findViewById(R.id.b_rit_crt);

        String p1a = getIntent().getStringExtra("pla1"); // Input Team A P1 name
        if (p1a != null) {
            aplayer1.setText(p1a);
            pl1a = p1a;
        } else {
            aplayer1.setText("");
            pl1a = "";
        }

        String p2a = getIntent().getStringExtra("pla2"); // Input Team A P2 name
        if (p2a != null) {
            aplayer2.setText(p2a);
            pl2a = p2a;
        } else {
            aplayer2.setText("");
            pl2a = "";
        }

        String p1b = getIntent().getStringExtra("plb1");// Input Team B P1 name
        if (p1b != null) {
            bplayer1.setText(p1b);
            pl1b = p1b;
        } else {
            bplayer1.setText("");
            pl1b = "";
        }

        String p2b = getIntent().getStringExtra("plb2");// Input Team B P2 name
        if (p2b != null) {
            bplayer2.setText(p2b);
            pl2b = p2b;
        } else {
            bplayer2.setText("");
            pl2b = "";
        }

        Intent i = getIntent();
        int val_serve_a = i.getIntExtra("serveA", 0); // Input Team A Score
        int val_serve_b = i.getIntExtra("serveB", 0);  // Input Team B Score

        if (val_serve_a == 1) {
            pointa.setEnabled(true);
            pointb.setEnabled(false);
            undoa.setEnabled(true);
            undob.setEnabled(false);
            sideout.setChecked(false);
            aright.setCardBackgroundColor(Color.parseColor("#f65151"));
        }
        if (val_serve_b == 1) {
            pointa.setEnabled(false);
            pointb.setEnabled(true);
            undoa.setEnabled(false);
            undob.setEnabled(true);
            sideout.setChecked(true);
            bright.setCardBackgroundColor(Color.parseColor("#f65151"));
        }

        teamA.setText(getString(R.string.team_a_doubles_label, pl1a, pl2a));
        teamB.setText(getString(R.string.team_b_doubles_label, pl1b, pl2b));

        pointa.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                count_a++;
                clr_count_A++;
                ascore.setText(String.valueOf(count_a));
                acenter.setText(String.valueOf(count_a));
                plinfo_team_A();
                cort_clr_A();
                if (soundManager != null) {
                    soundManager.playSound(R.raw.point);
                }
                checkGameOver();
            }
        }); // ...................................................Button Point A

        undoa.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                if (count_a <= 0) {
                    return;
                }
                count_a--;
                clr_count_A = Math.max(0, clr_count_A - 1);
                ascore.setText(String.valueOf(count_a));
                acenter.setText(String.valueOf(count_a));
                teama_crtinfo();
                cort_clr_A();
            }
        }); // ....................................................Button undo A

        pointb.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                count_b++;
                clr_count_B++;
                bscore.setText(String.valueOf(count_b));
                bcenter.setText(String.valueOf(count_b));
                plinfo_team_B();
                cort_clr_B();
                if (soundManager != null) {
                    soundManager.playSound(R.raw.point);
                }
                checkGameOver();
            }
        }); // ..................................................Button Point B

        undob.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                if (count_b <= 0) {
                    return;
                }
                count_b--;
                clr_count_B = Math.max(0, clr_count_B - 1);
                bscore.setText(String.valueOf(count_b));
                bcenter.setText(String.valueOf(count_b));
                teamb_crtinfo();
                cort_clr_B();
            }
        }); // ....................................................Button undo B

        sideout.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                if (isChecked) {
                    count_b++;
                    clr_count_B++;
                    bscore.setText(String.valueOf(count_b));
                    bcenter.setText(String.valueOf(count_b));
                    cort_clr_B();

                    if (soundManager != null) {
                        soundManager.playSound(R.raw.service_over);
                    }
                    count_voice_A = 1;
                    // --- side wise button enable and disable
                    pointa.setEnabled(false);
                    pointb.setEnabled(true);
                    undoa.setEnabled(false);
                    undob.setEnabled(true);
                    play_sound_code = 2;
                    checkGameOver();
                } else {
                    count_a++;
                    clr_count_A++;
                    ascore.setText(String.valueOf(count_a));
                    acenter.setText(String.valueOf(count_a));
                    cort_clr_A();

                    if (soundManager != null) {
                        soundManager.playSound(R.raw.service_over);
                    }
                    count_voice_B = 1;
                    // --- side wise button enable and disable
                    pointa.setEnabled(true);
                    pointb.setEnabled(false);
                    undoa.setEnabled(true);
                    undob.setEnabled(false);
                    play_sound_code = 1;
                    checkGameOver();
                }
            }
        });

        sound_play.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                if (play_sound_code == 1) {
                    sound_A_side();
                } else {
                    sound_B_side();
                }
                button_bg.playAnimation();
            }
        });

        game_over.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                if (soundManager != null) {
                    soundManager.playSound(R.raw.game_over);
                }

                Intent intent = new Intent(InternationalDoublesActivity.this, GameOver.class);
                intent.putExtra("pla1", pl1a);
                intent.putExtra("pla2", pl2a);
                intent.putExtra("plb1", pl1b);
                intent.putExtra("plb2", pl2b);
                intent.putExtra("a", count_a);
                intent.putExtra("b", count_b);
                startActivity(intent);
            }
        });
    } //..............End of onCreate

    public void plinfo_team_A() {
        if (plinfo_team_A == 1) {
            aplayer1.setText(pl1a);
            aplayer2.setText(pl2a);
            plinfo_team_A = 2;
        } else {
            aplayer1.setText(pl2a);
            aplayer2.setText(pl1a);
            plinfo_team_A = 1;
        }
    }

    public void plinfo_team_B() {
        if (plinfo_team_B == 1) {
            bplayer1.setText(pl1b);
            bplayer2.setText(pl2b);
            plinfo_team_B = 2;
        } else {
            bplayer1.setText(pl2b);
            bplayer2.setText(pl1b);
            plinfo_team_B = 1;
        }
    }

    public void teama_crtinfo() {
        if (count_a % 2 == 0) {
            aplayer1.setText(pl1a);
            aplayer2.setText(pl2a);
        } else if (count_a % 2 == 1) {
            aplayer1.setText(pl2a);
            aplayer2.setText(pl1a);
        }
    } // ................................Player name change Function of Team A

    public void cort_clr_A() {
        if (clr_count_A % 2 == 0) {
            aright.setCardBackgroundColor(Color.parseColor("#f65151"));
            alft.setCardBackgroundColor(Color.parseColor("#035409"));
            blft.setCardBackgroundColor(Color.parseColor("#035409"));
            bright.setCardBackgroundColor(Color.parseColor("#035409"));
        } else if (clr_count_A % 2 == 1) {
            alft.setCardBackgroundColor(Color.parseColor("#f65151"));
            aright.setCardBackgroundColor(Color.parseColor("#035409"));
            blft.setCardBackgroundColor(Color.parseColor("#035409"));
            bright.setCardBackgroundColor(Color.parseColor("#035409"));
        }
    } //......................................cort color change by point.

    public void teamb_crtinfo() {
        if (count_b % 2 == 0) {
            bplayer1.setText(pl1b);
            bplayer2.setText(pl2b);
        } else if (count_b % 2 == 1) {
            bplayer1.setText(pl2b);
            bplayer2.setText(pl1b);
        }
    } // ................................Player name change Function of Team B

    public void cort_clr_B() {
        if (clr_count_B % 2 == 0) {
            bright.setCardBackgroundColor(Color.parseColor("#f65151"));
            blft.setCardBackgroundColor(Color.parseColor("#035409"));
            aright.setCardBackgroundColor(Color.parseColor("#035409"));
            alft.setCardBackgroundColor(Color.parseColor("#035409"));
        } else if (clr_count_B % 2 == 1) {
            blft.setCardBackgroundColor(Color.parseColor("#f65151"));
            bright.setCardBackgroundColor(Color.parseColor("#035409"));
            aright.setCardBackgroundColor(Color.parseColor("#035409"));
            alft.setCardBackgroundColor(Color.parseColor("#035409"));
        }
    } //......................................cort color change by point.

    // .... sound play function A side
    public void sound_A_side() {
        boolean isSetPoint = (count_a >= 20 && (count_a - count_b >= 1)) || count_a == 29;
        if (soundManager != null) {
            soundManager.playScoreSequence(count_a, count_b, false, isSetPoint);
        }
    }

    // .... sound play function B side
    public void sound_B_side() {
        boolean isSetPoint = (count_b >= 20 && (count_b - count_a >= 1)) || count_b == 29;
        if (soundManager != null) {
            soundManager.playScoreSequence(count_b, count_a, false, isSetPoint);
        }
    }

    private void checkGameOver() {
        boolean aWins = (count_a >= 21 && (count_a - count_b >= 2)) || count_a == 30;
        boolean bWins = (count_b >= 21 && (count_b - count_a >= 2)) || count_b == 30;

        if (aWins || bWins) {
            if (soundManager != null) soundManager.playSound(R.raw.game_over);
            Intent intent = new Intent(this, GameOver.class);
            intent.putExtra("pla1", pl1a);
            intent.putExtra("pla2", pl2a); // For doubles
            intent.putExtra("plb1", pl1b);
            intent.putExtra("plb2", pl2b); // For doubles
            intent.putExtra("a", count_a);
            intent.putExtra("b", count_b);
            startActivity(intent);
            finish();
        } else if (courtSideHelper != null) {
            courtSideHelper.checkElevenPointSideChange(count_a, count_b);
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt("count_a", count_a);
        outState.putInt("count_b", count_b);
        outState.putInt("clr_count_A", clr_count_A);
        outState.putInt("clr_count_B", clr_count_B);
        outState.putInt("count_voice_A", count_voice_A);
        outState.putInt("count_voice_B", count_voice_B);
        outState.putInt("play_sound_code", play_sound_code);
        outState.putInt("plinfo_team_A", plinfo_team_A);
        outState.putInt("plinfo_team_B", plinfo_team_B);
        if (courtSideHelper != null) {
            courtSideHelper.onSaveInstanceState(outState);
        }
    }

    @Override
    protected void onRestoreInstanceState(Bundle savedInstanceState) {
        super.onRestoreInstanceState(savedInstanceState);
        count_a = savedInstanceState.getInt("count_a", 0);
        count_b = savedInstanceState.getInt("count_b", 0);
        clr_count_A = savedInstanceState.getInt("clr_count_A", 0);
        clr_count_B = savedInstanceState.getInt("clr_count_B", 0);
        count_voice_A = savedInstanceState.getInt("count_voice_A", 1);
        count_voice_B = savedInstanceState.getInt("count_voice_B", 1);
        play_sound_code = savedInstanceState.getInt("play_sound_code", 1);
        plinfo_team_A = savedInstanceState.getInt("plinfo_team_A", 0);
        plinfo_team_B = savedInstanceState.getInt("plinfo_team_B", 0);

        ascore.setText(String.valueOf(count_a));
        acenter.setText(String.valueOf(count_a));
        bscore.setText(String.valueOf(count_b));
        bcenter.setText(String.valueOf(count_b));
        if (courtSideHelper != null) {
            courtSideHelper.onRestoreInstanceState(savedInstanceState);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        BgmManager.get(this).pauseForScoring();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (exitHelper != null) {
            exitHelper.onDestroy();
        }
        if (courtSideHelper != null) {
            courtSideHelper.onDestroy();
        }
        if (soundManager != null) {
            soundManager.release();
        }
    }
}
