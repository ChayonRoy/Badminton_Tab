package com.chayonroy.BadmintonTab;

import androidx.appcompat.app.AppCompatActivity;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.RadioGroup;

public class InternationalDobulesFormActivity extends AppCompatActivity {
    Button start;
    EditText apl1,apl2,bpl1,bpl2;
    int serveA = 0, serveB = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_international_dobules_form);
        InsetsHelper.applySystemBarPadding(findViewById(R.id.intlFormContent), true);
        apl1=findViewById(R.id.aplayer1);
        apl2=findViewById(R.id.aplayer2);
        bpl1=findViewById(R.id.bplayer1);
        bpl2=findViewById(R.id.bplayer2);

        start=findViewById(R.id.StartMatch);

        RadioGroup serveRadioGroup = findViewById(R.id.serveRadioGroup);
        serveRadioGroup.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId == R.id.radioButtonA) {
                serveA = 1;
                serveB = 0;
            } else if (checkedId == R.id.radioButtonB) {
                serveA = 0;
                serveB = 1;
            }
        });

        start.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                String p1a=apl1.getText().toString();
                String p2a=apl2.getText().toString();
                String p1b=bpl1.getText().toString();
                String p2b=bpl2.getText().toString();

                Intent intent = new Intent(InternationalDobulesFormActivity.this,InternationalDoublesActivity.class);
                intent.putExtra("pla1",p1a);
                intent.putExtra("pla2",p2a);
                intent.putExtra("plb1",p1b);
                intent.putExtra("plb2",p2b);
                intent.putExtra("serveA",serveA);
                intent.putExtra("serveB",serveB);
                startActivity(intent);
            }
        });// Button Start Match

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