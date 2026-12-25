package com.chayonroy.BadmintonTab;

import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.RelativeSizeSpan;
import android.view.View;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.TextView;
import android.widget.ToggleButton;

import com.airbnb.lottie.LottieAnimationView;

public class DoublesActivity extends AppCompatActivity {

    Button pointa, pointb, undoa, undob, A_2nd_srv, B_2nd_srv, sound_play, game_over;
    ToggleButton sideout;
    LottieAnimationView button_bg;

    TextView ascore, bscore, acenter, bcenter;
    TextView aplayer1, aplayer2, bplayer1, bplayer2, teamA, teamB;

    int count_a = 0, count_b = 0, clr_count_A = 0, clr_count_B = 0;
    int count_voice_A = 1, count_voice_B = 1;
    int play_sound_code = 1;

    String pl1a, pl2a, pl1b, pl2b;
    CardView alft, aright, blft, bright;

    private SoundManager soundManager;
    private CourtSideHelper courtSideHelper;
    private MatchExitHelper exitHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_doubles);
        InsetsHelper.applySystemBarPadding(findViewById(R.id.doublesRoot), false);

        soundManager = new SoundManager(this);

        pointa = findViewById(R.id.point_a);
        undoa = findViewById(R.id.undo_a);
        pointb = findViewById(R.id.point_b);
        undob = findViewById(R.id.undo_b);
        A_2nd_srv = findViewById(R.id.button);
        B_2nd_srv = findViewById(R.id.B_2nd_service);
        sideout = findViewById(R.id.side_out);
        sound_play = findViewById(R.id.sound_play);
        game_over = findViewById(R.id.button3);
        button_bg = findViewById(R.id.voice_play_bg);

        courtSideHelper = new CourtSideHelper(
                this,
                findViewById(R.id.doublesRoot),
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
            A_2nd_srv.setEnabled(true);
            B_2nd_srv.setEnabled(false);
            sideout.setChecked(false);
            aright.setCardBackgroundColor(Color.parseColor("#f65151"));
        }
        if (val_serve_b == 1) {
            pointa.setEnabled(false);
            pointb.setEnabled(true);
            undoa.setEnabled(false);
            undob.setEnabled(true);
            A_2nd_srv.setEnabled(false);
            B_2nd_srv.setEnabled(true);
            sideout.setChecked(true);
            bright.setCardBackgroundColor(Color.parseColor("#f65151"));
        }

        teamA.setText(getString(R.string.team_a_doubles_label, pl1a, pl2a));
        teamB.setText(getString(R.string.team_b_doubles_label, pl1b, pl2b));

        service_no_a();
        service_no_b();

        pointa.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                count_a++;
                clr_count_A++;
                ascore.setText(String.valueOf(count_a));
                acenter.setText(String.valueOf(count_a));
                teama_crtinfo();
                cort_clr_A();
                if (soundManager != null) {
                    soundManager.playSound(R.raw.point);
                }
                checkGameOver();
            }
        });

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
        });

        pointb.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                count_b++;
                clr_count_B++;
                bscore.setText(String.valueOf(count_b));
                bcenter.setText(String.valueOf(count_b));
                teamb_crtinfo();
                cort_clr_B();
                if (soundManager != null) {
                    soundManager.playSound(R.raw.point);
                }
                checkGameOver();
            }
        });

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
        });

        // Toggleable 1st <-> 2nd Service button so an accidental tap can be undone immediately.
        A_2nd_srv.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                if (count_voice_A == 1) {
                    count_voice_A = 2;
                    clr_count_A++;
                    cort_clr_A();
                    service_no_a();
                    if (soundManager != null) {
                        soundManager.playSound(R.raw.second_service);
                    }
                } else {
                    count_voice_A = 1;
                    clr_count_A = Math.max(0, clr_count_A - 1);
                    cort_clr_A();
                    service_no_a();
                }
            }
        });

        B_2nd_srv.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                if (count_voice_B == 1) {
                    count_voice_B = 2;
                    clr_count_B++;
                    cort_clr_B();
                    service_no_b();
                    if (soundManager != null) {
                        soundManager.playSound(R.raw.second_service);
                    }
                } else {
                    count_voice_B = 1;
                    clr_count_B = Math.max(0, clr_count_B - 1);
                    cort_clr_B();
                    service_no_b();
                }
            }
        });

        sideout.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                if (isChecked) {
                    clr_count_A = 0;
                    aright.setCardBackgroundColor(Color.parseColor("#035409"));
                    alft.setCardBackgroundColor(Color.parseColor("#035409"));
                    bright.setCardBackgroundColor(Color.parseColor("#f65151"));
                    if (soundManager != null) {
                        soundManager.playSound(R.raw.service_over);
                    }
                    count_voice_A = 1;
                    pointa.setEnabled(false);
                    pointb.setEnabled(true);
                    undoa.setEnabled(false);
                    undob.setEnabled(true);
                    A_2nd_srv.setEnabled(false);
                    B_2nd_srv.setEnabled(true);
                    play_sound_code = 2;
                    service_no_a();
                    service_no_b();
                } else {
                    clr_count_B = 0;
                    blft.setCardBackgroundColor(Color.parseColor("#035409"));
                    bright.setCardBackgroundColor(Color.parseColor("#035409"));
                    aright.setCardBackgroundColor(Color.parseColor("#f65151"));
                    if (soundManager != null) {
                        soundManager.playSound(R.raw.service_over);
                    }
                    count_voice_B = 1;
                    pointa.setEnabled(true);
                    pointb.setEnabled(false);
                    undoa.setEnabled(true);
                    undob.setEnabled(false);
                    A_2nd_srv.setEnabled(true);
                    B_2nd_srv.setEnabled(false);
                    play_sound_code = 1;
                    service_no_a();
                    service_no_b();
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

                Intent intent = new Intent(DoublesActivity.this, GameOver.class);
                intent.putExtra("pla1", pl1a);
                intent.putExtra("pla2", pl2a);
                intent.putExtra("plb1", pl1b);
                intent.putExtra("plb2", pl2b);
                intent.putExtra("a", count_a);
                intent.putExtra("b", count_b);
                startActivity(intent);
            }
        });

    }//..............End of onCreate

    public void teama_crtinfo() {
        if (count_a % 2 == 0) {
            aplayer1.setText(pl1a);
            aplayer2.setText(pl2a);
        } else if (count_a % 2 == 1) {
            aplayer1.setText(pl2a);
            aplayer2.setText(pl1a);
        }
    }

    public void cort_clr_A() {
        if (clr_count_A % 2 == 0) {
            aright.setCardBackgroundColor(Color.parseColor("#f65151"));
            alft.setCardBackgroundColor(Color.parseColor("#035409"));
        } else if (clr_count_A % 2 == 1) {
            alft.setCardBackgroundColor(Color.parseColor("#f65151"));
            aright.setCardBackgroundColor(Color.parseColor("#035409"));
        }
    }

    public void teamb_crtinfo() {
        if (count_b % 2 == 0) {
            bplayer1.setText(pl1b);
            bplayer2.setText(pl2b);
        } else if (count_b % 2 == 1) {
            bplayer1.setText(pl2b);
            bplayer2.setText(pl1b);
        }
    }

    public void cort_clr_B() {
        if (clr_count_B % 2 == 0) {
            bright.setCardBackgroundColor(Color.parseColor("#f65151"));
            blft.setCardBackgroundColor(Color.parseColor("#035409"));
        } else if (clr_count_B % 2 == 1) {
            blft.setCardBackgroundColor(Color.parseColor("#f65151"));
            bright.setCardBackgroundColor(Color.parseColor("#035409"));
        }
    }

    public void sound_A_side() {
        boolean isSetPoint = (count_a >= 20 && (count_a - count_b >= 1)) || count_a == 29;
        if (soundManager != null) {
            soundManager.playScoreSequence(count_a, count_voice_A, count_b, false, isSetPoint);
        }
    }

    public void sound_B_side() {
        boolean isSetPoint = (count_b >= 20 && (count_b - count_a >= 1)) || count_b == 29;
        if (soundManager != null) {
            soundManager.playScoreSequence(count_b, count_voice_B, count_a, false, isSetPoint);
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

    public void service_no_a() {
        applyServiceButtonStyle(A_2nd_srv, count_voice_A == 1);
    }

    public void service_no_b() {
        applyServiceButtonStyle(B_2nd_srv, count_voice_B == 1);
    }

    private void applyServiceButtonStyle(Button button, boolean isFirstService) {
        String label = isFirstService ? "1st\nService" : "2nd\nService";
        SpannableString styled = new SpannableString(label);
        int newlineIndex = label.indexOf('\n');
        // Larger bold ordinal ("1st"/"2nd") above compact "Service" subtitle
        styled.setSpan(new RelativeSizeSpan(1.22f), 0, newlineIndex, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        styled.setSpan(new RelativeSizeSpan(0.84f), newlineIndex + 1, label.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        button.setText(styled);
        button.setBackgroundResource(isFirstService ? R.drawable.btn_srv_first : R.drawable.btn_srv_second);
        button.setAlpha(button.isEnabled() ? 1.0f : 0.45f);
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

        ascore.setText(String.valueOf(count_a));
        acenter.setText(String.valueOf(count_a));
        bscore.setText(String.valueOf(count_b));
        bcenter.setText(String.valueOf(count_b));

        service_no_a();
        service_no_b();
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
