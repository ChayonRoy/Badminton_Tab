package com.chayonroy.BadmintonTab;

import android.app.Activity;
import android.app.Dialog;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.ToggleButton;

import androidx.constraintlayout.widget.ConstraintLayout;

final class CourtSideHelper {
    private static final String KEY_SIDES_SWAPPED = "side_swapped";
    private static final String KEY_SIDE_CHANGE_HANDLED = "side_change_handled";

    private final Activity activity;
    private final ConstraintLayout rootLayout;
    private final ConstraintLayout courtContainer;
    private final View leftControls;
    private final View rightControls;
    private final ToggleButton sideOutToggle;

    private final LinearLayout teamAGroup;
    private final LinearLayout teamBGroup;
    private final TextView teamAName;
    private final TextView teamBName;
    private final TextView teamAScore;
    private final TextView teamBScore;

    private final View aLftCrt;
    private final View aRitCrt;
    private final View bRitCrt;
    private final View bLftCrt;
    private final View labelA;
    private final View labelB;
    private final View scoreCenterA;
    private final View scoreCenterB;

    private boolean isSidesSwapped = false;
    private boolean sideChangeHandled = false;
    private Dialog pendingDialog;

    CourtSideHelper(
            Activity activity,
            ConstraintLayout rootLayout,
            ConstraintLayout courtContainer,
            ToggleButton sideOutToggle,
            Button rotateButton
    ) {
        this.activity = activity;
        this.rootLayout = rootLayout;
        this.courtContainer = courtContainer;
        this.leftControls = rootLayout.findViewById(R.id.leftControls);
        this.rightControls = rootLayout.findViewById(R.id.rightControls);
        this.sideOutToggle = sideOutToggle;

        this.teamAGroup = rootLayout.findViewById(R.id.teamAGroup);
        this.teamBGroup = rootLayout.findViewById(R.id.teamBGroup);
        this.teamAName = rootLayout.findViewById(R.id.TeamA);
        this.teamBName = rootLayout.findViewById(R.id.TeamB);
        this.teamAScore = rootLayout.findViewById(R.id.ascore);
        this.teamBScore = rootLayout.findViewById(R.id.BScore);

        this.aLftCrt = courtContainer.findViewById(R.id.a_lft_crt);
        this.aRitCrt = courtContainer.findViewById(R.id.a_rit_crt);
        this.bRitCrt = courtContainer.findViewById(R.id.b_rit_crt);
        this.bLftCrt = courtContainer.findViewById(R.id.b_lft_crt);
        this.labelA = courtContainer.findViewById(R.id.textView2);
        this.labelB = courtContainer.findViewById(R.id.textView3);
        this.scoreCenterA = courtContainer.findViewById(R.id.ascorecen);
        this.scoreCenterB = courtContainer.findViewById(R.id.bscorecen);

        // Single-click manual Rotate button: always prompts and can be pressed again to undo.
        rotateButton.setOnClickListener(v -> showSideChangePrompt(false));
    }

    void checkElevenPointSideChange(int countA, int countB) {
        if (sideChangeHandled || (countA < 11 && countB < 11)) {
            return;
        }
        sideChangeHandled = true;
        showSideChangePrompt(true);
    }

    private void showSideChangePrompt(boolean isElevenPointPrompt) {
        if (activity.isFinishing() || activity.isDestroyed()) {
            return;
        }
        dismissDialog();

        View content = LayoutInflater.from(activity).inflate(
                R.layout.dialog_side_change,
                activity.findViewById(android.R.id.content),
                false
        );
        TextView badge = content.findViewById(R.id.dialogMilestoneBadge);
        TextView leftChip = content.findViewById(R.id.dialogCurrentLeft);
        TextView rightChip = content.findViewById(R.id.dialogCurrentRight);
        Button btnNo = content.findViewById(R.id.btnDialogNo);
        Button btnYes = content.findViewById(R.id.btnDialogYes);

        if (badge != null) {
            badge.setText(isElevenPointPrompt ? "11 POINTS REACHED" : (isSidesSwapped ? "RESTORE SIDES" : "CHANGE SIDES"));
        }

        updateTeamChips(leftChip, rightChip, !isSidesSwapped);

        Dialog dialog = new Dialog(activity);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(content);
        dialog.setCancelable(false);
        dialog.setCanceledOnTouchOutside(false);

        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            DisplayMetrics dm = activity.getResources().getDisplayMetrics();
            int maxWidthPx = (int) (360 * dm.density);
            int width = Math.min((int) (dm.widthPixels * 0.85f), maxWidthPx);
            window.setLayout(width, WindowManager.LayoutParams.WRAP_CONTENT);
        }

        btnYes.setOnClickListener(v -> {
            dialog.dismiss();
            pendingDialog = null;
            rotateSides();
        });
        btnNo.setOnClickListener(v -> {
            dialog.dismiss();
            pendingDialog = null;
        });

        pendingDialog = dialog;
        dialog.show();
    }

    private void updateTeamChips(TextView leftChip, TextView rightChip, boolean swapped) {
        if (leftChip == null || rightChip == null) {
            return;
        }
        if (swapped) {
            leftChip.setText("B");
            leftChip.setBackgroundResource(R.drawable.bg_side_chip_b);
            rightChip.setText("A");
            rightChip.setBackgroundResource(R.drawable.bg_side_chip_a);
        } else {
            leftChip.setText("A");
            leftChip.setBackgroundResource(R.drawable.bg_side_chip_a);
            rightChip.setText("B");
            rightChip.setBackgroundResource(R.drawable.bg_side_chip_b);
        }
    }

    private void rotateSides() {
        isSidesSwapped = !isSidesSwapped;
        applySidePositions();
    }

    private void applySidePositions() {
        // 1. Swap top scoreboard groups (Team A <-> Team B) around the center Rotate button.
        applyTopBarSwap();

        // 2. Swap Left / Right control rails (Team A <-> Team B) directly via LayoutParams.
        ConstraintLayout.LayoutParams leftLp = (ConstraintLayout.LayoutParams) leftControls.getLayoutParams();
        ConstraintLayout.LayoutParams courtLp = (ConstraintLayout.LayoutParams) courtContainer.getLayoutParams();
        ConstraintLayout.LayoutParams rightLp = (ConstraintLayout.LayoutParams) rightControls.getLayoutParams();

        clearHorizontalConstraints(leftLp);
        clearHorizontalConstraints(courtLp);
        clearHorizontalConstraints(rightLp);

        if (isSidesSwapped) {
            rightLp.startToStart = ConstraintLayout.LayoutParams.PARENT_ID;
            courtLp.startToEnd = R.id.rightControls;
            courtLp.endToStart = R.id.leftControls;
            leftLp.endToEnd = ConstraintLayout.LayoutParams.PARENT_ID;
        } else {
            leftLp.startToStart = ConstraintLayout.LayoutParams.PARENT_ID;
            courtLp.startToEnd = R.id.leftControls;
            courtLp.endToStart = R.id.rightControls;
            rightLp.endToEnd = ConstraintLayout.LayoutParams.PARENT_ID;
        }

        leftControls.setLayoutParams(leftLp);
        courtContainer.setLayoutParams(courtLp);
        rightControls.setLayoutParams(rightLp);

        // 3. Flip all court cards diagonally (180-degree court side change with upright text)
        //    and swap center A/B labels + scores horizontally.
        if (isSidesSwapped) {
            placeViewInBox(aLftCrt, R.id.guideRightInner, R.id.guideRightOuter, R.id.guideMidBottom, R.id.guideBottomEdge);
            placeViewInBox(aRitCrt, R.id.guideRightInner, R.id.guideRightOuter, R.id.guideTopEdge, R.id.guideMidTop);
            placeViewInBox(bRitCrt, R.id.guideLeftOuter, R.id.guideLeftInner, R.id.guideMidBottom, R.id.guideBottomEdge);
            placeViewInBox(bLftCrt, R.id.guideLeftOuter, R.id.guideLeftInner, R.id.guideTopEdge, R.id.guideMidTop);

            placeViewInBox(labelA, R.id.guideNet, R.id.guideCenterEnd, R.id.guideTopEdge, R.id.guideCenterLabelEnd);
            placeViewInBox(labelB, R.id.guideCenterStart, R.id.guideNet, R.id.guideTopEdge, R.id.guideCenterLabelEnd);
            placeViewInBox(scoreCenterA, R.id.guideNet, R.id.guideCenterEnd, R.id.guideCenterLabelEnd, R.id.guideCenterScoreEnd);
            placeViewInBox(scoreCenterB, R.id.guideCenterStart, R.id.guideNet, R.id.guideCenterLabelEnd, R.id.guideCenterScoreEnd);
        } else {
            placeViewInBox(aLftCrt, R.id.guideLeftOuter, R.id.guideLeftInner, R.id.guideTopEdge, R.id.guideMidTop);
            placeViewInBox(aRitCrt, R.id.guideLeftOuter, R.id.guideLeftInner, R.id.guideMidBottom, R.id.guideBottomEdge);
            placeViewInBox(bRitCrt, R.id.guideRightInner, R.id.guideRightOuter, R.id.guideTopEdge, R.id.guideMidTop);
            placeViewInBox(bLftCrt, R.id.guideRightInner, R.id.guideRightOuter, R.id.guideMidBottom, R.id.guideBottomEdge);

            placeViewInBox(labelA, R.id.guideCenterStart, R.id.guideNet, R.id.guideTopEdge, R.id.guideCenterLabelEnd);
            placeViewInBox(labelB, R.id.guideNet, R.id.guideCenterEnd, R.id.guideTopEdge, R.id.guideCenterLabelEnd);
            placeViewInBox(scoreCenterA, R.id.guideCenterStart, R.id.guideNet, R.id.guideCenterLabelEnd, R.id.guideCenterScoreEnd);
            placeViewInBox(scoreCenterB, R.id.guideNet, R.id.guideCenterEnd, R.id.guideCenterLabelEnd, R.id.guideCenterScoreEnd);
        }

        courtContainer.requestLayout();
        rootLayout.requestLayout();

        // 4. Flip the side-out toggle shuttlecock graphic so it matches the swapped sides.
        sideOutToggle.setBackgroundResource(isSidesSwapped ? R.drawable.toggle_bg_swapped : R.drawable.toggle_bg);
    }

    private void applyTopBarSwap() {
        if (teamAGroup == null || teamBGroup == null) {
            return;
        }
        int gapPx = (int) (14 * activity.getResources().getDisplayMetrics().density);
        int endBtnGapPx = (int) (10 * activity.getResources().getDisplayMetrics().density);

        ConstraintLayout.LayoutParams lpA = (ConstraintLayout.LayoutParams) teamAGroup.getLayoutParams();
        ConstraintLayout.LayoutParams lpB = (ConstraintLayout.LayoutParams) teamBGroup.getLayoutParams();
        clearHorizontalConstraints(lpA);
        clearHorizontalConstraints(lpB);

        if (isSidesSwapped) {
            // Team B sits left of Rotate, Team A sits right of Rotate
            lpB.startToStart = ConstraintLayout.LayoutParams.PARENT_ID;
            lpB.endToStart = R.id.btn_auto_rotate;
            lpB.setMarginStart(0);
            lpB.setMarginEnd(gapPx);

            lpA.startToEnd = R.id.btn_auto_rotate;
            lpA.endToStart = R.id.button3;
            lpA.setMarginStart(gapPx);
            lpA.setMarginEnd(endBtnGapPx);

            orderGroup(teamBGroup, teamBName, teamBScore, true);
            orderGroup(teamAGroup, teamAName, teamAScore, false);
        } else {
            // Team A sits left of Rotate, Team B sits right of Rotate
            lpA.startToStart = ConstraintLayout.LayoutParams.PARENT_ID;
            lpA.endToStart = R.id.btn_auto_rotate;
            lpA.setMarginStart(0);
            lpA.setMarginEnd(gapPx);

            lpB.startToEnd = R.id.btn_auto_rotate;
            lpB.endToStart = R.id.button3;
            lpB.setMarginStart(gapPx);
            lpB.setMarginEnd(endBtnGapPx);

            orderGroup(teamAGroup, teamAName, teamAScore, true);
            orderGroup(teamBGroup, teamBName, teamBScore, false);
        }

        teamAGroup.setLayoutParams(lpA);
        teamBGroup.setLayoutParams(lpB);
    }

    private void orderGroup(LinearLayout group, TextView name, TextView score, boolean onLeft) {
        if (name == null || score == null) {
            return;
        }
        int spacePx = (int) (10 * activity.getResources().getDisplayMetrics().density);
        group.removeAllViews();
        LinearLayout.LayoutParams nameLp = (LinearLayout.LayoutParams) name.getLayoutParams();
        LinearLayout.LayoutParams scoreLp = (LinearLayout.LayoutParams) score.getLayoutParams();

        if (onLeft) {
            // [ Name   SCORE ] -> Rotate
            name.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
            scoreLp.setMarginStart(spacePx);
            scoreLp.setMarginEnd(0);
            group.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
            group.addView(name, nameLp);
            group.addView(score, scoreLp);
        } else {
            // Rotate <- [ SCORE   Name ]
            name.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
            scoreLp.setMarginStart(0);
            scoreLp.setMarginEnd(spacePx);
            group.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
            group.addView(score, scoreLp);
            group.addView(name, nameLp);
        }
    }

    private void clearHorizontalConstraints(ConstraintLayout.LayoutParams lp) {
        lp.leftToLeft = ConstraintLayout.LayoutParams.UNSET;
        lp.leftToRight = ConstraintLayout.LayoutParams.UNSET;
        lp.rightToLeft = ConstraintLayout.LayoutParams.UNSET;
        lp.rightToRight = ConstraintLayout.LayoutParams.UNSET;
        lp.startToStart = ConstraintLayout.LayoutParams.UNSET;
        lp.startToEnd = ConstraintLayout.LayoutParams.UNSET;
        lp.endToStart = ConstraintLayout.LayoutParams.UNSET;
        lp.endToEnd = ConstraintLayout.LayoutParams.UNSET;
    }

    private void placeViewInBox(View view, int leftGuide, int rightGuide, int topGuide, int bottomGuide) {
        if (view == null) {
            return;
        }
        ConstraintLayout.LayoutParams lp = (ConstraintLayout.LayoutParams) view.getLayoutParams();
        clearHorizontalConstraints(lp);
        lp.topToTop = ConstraintLayout.LayoutParams.UNSET;
        lp.topToBottom = topGuide;
        lp.bottomToTop = bottomGuide;
        lp.bottomToBottom = ConstraintLayout.LayoutParams.UNSET;
        lp.startToEnd = leftGuide;
        lp.endToStart = rightGuide;
        view.setLayoutParams(lp);
    }

    void onSaveInstanceState(Bundle outState) {
        outState.putBoolean(KEY_SIDES_SWAPPED, isSidesSwapped);
        outState.putBoolean(KEY_SIDE_CHANGE_HANDLED, sideChangeHandled);
    }

    void onRestoreInstanceState(Bundle savedInstanceState) {
        isSidesSwapped = savedInstanceState.getBoolean(KEY_SIDES_SWAPPED, false);
        sideChangeHandled = savedInstanceState.getBoolean(KEY_SIDE_CHANGE_HANDLED, false);
        applySidePositions();
    }

    void onDestroy() {
        dismissDialog();
    }

    private void dismissDialog() {
        if (pendingDialog != null) {
            if (pendingDialog.isShowing()) {
                pendingDialog.dismiss();
            }
            pendingDialog = null;
        }
    }
}
