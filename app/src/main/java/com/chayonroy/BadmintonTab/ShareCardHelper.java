package com.chayonroy.BadmintonTab;

import android.app.Activity;
import android.content.ClipData;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.util.Log;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Generates a high-resolution 1080x1350 (4:5 portrait) social share card
 * tailored for Instagram, Facebook, WhatsApp, Telegram, and other platforms.
 */
final class ShareCardHelper {
    private static final String TAG = "ShareCardHelper";
    private static final String SHARE_DIR = "shared_results";
    private static final int CARD_W = 1080;
    private static final int CARD_H = 1350;

    private ShareCardHelper() {
    }

    static void shareMatchResult(
            @NonNull Activity activity,
            @NonNull String teamAName,
            @NonNull String teamBName,
            int scoreA,
            int scoreB
    ) {
        try {
            Bitmap card = createShareCardBitmap(activity, teamAName, teamBName, scoreA, scoreB);
            File imageFile = saveCardToCache(activity, card);
            card.recycle();

            Uri contentUri = FileProvider.getUriForFile(
                    activity,
                    activity.getPackageName() + ".fileprovider",
                    imageFile
            );

            String caption = buildCaption(activity, teamAName, teamBName, scoreA, scoreB);

            Intent shareIntent = new Intent(Intent.ACTION_SEND);
            shareIntent.setType("image/png");
            shareIntent.putExtra(Intent.EXTRA_STREAM, contentUri);
            shareIntent.putExtra(Intent.EXTRA_TEXT, caption);
            shareIntent.setClipData(ClipData.newRawUri("Match Result", contentUri));
            shareIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);

            Intent chooser = Intent.createChooser(
                    shareIntent,
                    activity.getString(R.string.share_chooser_title)
            );
            activity.startActivity(chooser);
        } catch (Exception e) {
            Log.e(TAG, "Failed to share match result card", e);
            Toast.makeText(activity, R.string.share_error, Toast.LENGTH_SHORT).show();
        }
    }

    @NonNull
    private static String buildCaption(
            @NonNull Context context,
            @NonNull String teamAName,
            @NonNull String teamBName,
            int scoreA,
            int scoreB
    ) {
        String storeUrl = context.getString(R.string.play_store_url);
        if (scoreA > scoreB) {
            return context.getString(R.string.share_caption_win, teamAName, scoreA, scoreB, teamBName, storeUrl);
        } else if (scoreB > scoreA) {
            return context.getString(R.string.share_caption_win, teamBName, scoreB, scoreA, teamAName, storeUrl);
        } else {
            return context.getString(R.string.share_caption_draw, teamAName, scoreA, teamBName, scoreB, storeUrl);
        }
    }

    @NonNull
    private static File saveCardToCache(@NonNull Context context, @NonNull Bitmap bitmap) throws IOException {
        File dir = new File(context.getCacheDir(), SHARE_DIR);
        if (!dir.exists() && !dir.mkdirs()) {
            throw new IOException("Could not create cache directory: " + dir);
        }

        // Clean up older generated cards so cache stays tiny.
        File[] existing = dir.listFiles();
        if (existing != null) {
            for (File f : existing) {
                //noinspection ResultOfMethodCallIgnored
                f.delete();
            }
        }

        File outFile = new File(dir, "badminton_result_" + System.currentTimeMillis() + ".png");
        try (FileOutputStream fos = new FileOutputStream(outFile)) {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos);
            fos.flush();
        }
        return outFile;
    }

    @NonNull
    private static Bitmap createShareCardBitmap(
            @NonNull Context context,
            @NonNull String teamAName,
            @NonNull String teamBName,
            int scoreA,
            int scoreB
    ) {
        Bitmap bitmap = Bitmap.createBitmap(CARD_W, CARD_H, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        // 1. Rich Stadium Gradient Backdrop
        paint.setShader(new LinearGradient(
                0f, 0f, CARD_W, CARD_H,
                new int[]{0xFF0A0F24, 0xFF191342, 0xFF100C24},
                new float[]{0f, 0.52f, 1f},
                Shader.TileMode.CLAMP
        ));
        canvas.drawRect(0f, 0f, CARD_W, CARD_H, paint);
        paint.setShader(null);

        // Ambient glow orbs (Indigo left, Coral right, Gold top)
        drawGlow(canvas, paint, CARD_W * 0.16f, CARD_H * 0.44f, 460f, 0x387C80FD);
        drawGlow(canvas, paint, CARD_W * 0.84f, CARD_H * 0.44f, 460f, 0x34FF5E6C);
        drawGlow(canvas, paint, CARD_W * 0.50f, CARD_H * 0.16f, 380f, 0x26FFD166);

        // Subtle badminton court background watermark lines
        drawCourtWatermark(canvas, paint);

        // Subtle outer border frame
        Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setStrokeWidth(3f);
        borderPaint.setColor(0x2EFFFFFF);
        canvas.drawRoundRect(new RectF(34f, 34f, CARD_W - 34f, CARD_H - 34f), 44f, 44f, borderPaint);

        // 2. Bigger Logo on Left + Brand Title & Subtitle on Right
        float logoSize = 156f;
        float headerY = 78f;
        Bitmap logo = loadAppLogoBitmap(context, (int) logoSize);

        TextPaint titlePaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        titlePaint.setColor(Color.WHITE);
        titlePaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        titlePaint.setTextSize(50f);

        TextPaint subPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        subPaint.setColor(0xFFB9B5CE);
        subPaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        subPaint.setTextSize(22f);
        subPaint.setLetterSpacing(0.14f);

        String brandTitle = context.getString(R.string.app_name).toUpperCase(Locale.US);
        String brandSub = context.getString(R.string.share_card_subtitle);
        float textW = Math.max(titlePaint.measureText(brandTitle), subPaint.measureText(brandSub));
        float logoGap = 32f;
        float groupW = logoSize + logoGap + textW;
        float groupStartX = (CARD_W - groupW) * 0.5f;

        if (logo != null) {
            RectF logoRect = new RectF(groupStartX, headerY, groupStartX + logoSize, headerY + logoSize);
            drawGlow(canvas, paint, logoRect.centerX(), logoRect.centerY(), 125f, 0x337C80FD);

            canvas.save();
            Path clip = new Path();
            clip.addRoundRect(logoRect, 38f, 38f, Path.Direction.CW);
            canvas.clipPath(clip);
            Paint logoPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
            canvas.drawBitmap(logo, null, logoRect, logoPaint);
            canvas.restore();

            borderPaint.setStrokeWidth(3.5f);
            borderPaint.setColor(0x66FFFFFF);
            canvas.drawRoundRect(logoRect, 38f, 38f, borderPaint);
            logo.recycle();
        }

        float textX = groupStartX + logoSize + logoGap;
        canvas.drawText(brandTitle, textX, headerY + 72f, titlePaint);
        canvas.drawText(brandSub, textX, headerY + 112f, subPaint);

        // 3. Match Complete + Date Pill
        TextPaint badgePaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        badgePaint.setColor(0xFFFFD166);
        badgePaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        badgePaint.setTextSize(22f);
        badgePaint.setLetterSpacing(0.10f);

        String dateText = new SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(new Date());
        String matchDateLine = "MATCH COMPLETE  •  " + dateText.toUpperCase(Locale.US);
        float pillTextW = badgePaint.measureText(matchDateLine);
        RectF pillRect = new RectF(
                (CARD_W - pillTextW) * 0.5f - 32f,
                274f,
                (CARD_W + pillTextW) * 0.5f + 32f,
                322f
        );
        paint.setAlpha(255);
        paint.setColor(0x28FFD166);
        canvas.drawRoundRect(pillRect, 24f, 24f, paint);
        borderPaint.setStrokeWidth(2f);
        borderPaint.setColor(0x99FFD166);
        canvas.drawRoundRect(pillRect, 24f, 24f, borderPaint);
        badgePaint.setTextAlign(Paint.Align.CENTER);
        canvas.drawText(matchDateLine, CARD_W * 0.5f, 306f, badgePaint);

        // Winner Headline (smaller) + Winner Player Name(s) (bigger & bolder)
        boolean teamAWon = scoreA > scoreB;
        boolean teamBWon = scoreB > scoreA;
        String headline = teamAWon
                ? context.getString(R.string.team_a_wins).toUpperCase(Locale.US)
                : (teamBWon
                ? context.getString(R.string.team_b_wins).toUpperCase(Locale.US)
                : context.getString(R.string.match_draw).toUpperCase(Locale.US));

        String winnerNames = teamAWon
                ? teamAName
                : (teamBWon ? teamBName : teamAName + "  vs  " + teamBName);

        TextPaint winnerPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        winnerPaint.setColor(0xFFE6E3FA);
        winnerPaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        winnerPaint.setTextSize(42f);
        winnerPaint.setLetterSpacing(0.06f);
        winnerPaint.setTextAlign(Paint.Align.CENTER);
        canvas.drawText(headline, CARD_W * 0.5f, 386f, winnerPaint);

        TextPaint winnerNamePaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        winnerNamePaint.setColor(0xFFFFD166);
        winnerNamePaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        winnerNamePaint.setTextSize(50f);
        winnerNamePaint.setTextAlign(Paint.Align.CENTER);
        winnerNamePaint.setShadowLayer(18f, 0f, 4f, 0x55FFD166);
        String fittedWinnerNames = fitSingleLine(winnerNames, winnerNamePaint, CARD_W - 140f);
        canvas.drawText(fittedWinnerNames, CARD_W * 0.5f, 448f, winnerNamePaint);

        // 4. Side-by-Side Team Scoreboard Cards
        float cardTop = 492f;
        float cardBottom = 994f;
        float sidePad = 68f;
        float centerGap = 52f;
        float singleCardW = (CARD_W - sidePad * 2f - centerGap) * 0.5f;

        RectF cardARect = new RectF(sidePad, cardTop, sidePad + singleCardW, cardBottom);
        RectF cardBRect = new RectF(CARD_W - sidePad - singleCardW, cardTop, CARD_W - sidePad, cardBottom);

        drawTeamCard(canvas, cardARect, "TEAM A", teamAName, scoreA, 0xFF7C80FD, teamAWon);
        drawTeamCard(canvas, cardBRect, "TEAM B", teamBName, scoreB, 0xFFFF6B78, teamBWon);

        // Centered VS Circle Badge overlapping between cards
        float vsCx = CARD_W * 0.5f;
        float vsCy = (cardTop + cardBottom) * 0.5f;
        float vsR = 50f;
        paint.setAlpha(255);
        paint.setShader(new LinearGradient(
                vsCx - vsR, vsCy - vsR, vsCx + vsR, vsCy + vsR,
                0xFF6A4DFF, 0xFFD93F87, Shader.TileMode.CLAMP
        ));
        canvas.drawCircle(vsCx, vsCy, vsR, paint);
        paint.setShader(null);
        borderPaint.setStrokeWidth(5f);
        borderPaint.setColor(0xFF151232);
        canvas.drawCircle(vsCx, vsCy, vsR, borderPaint);

        TextPaint vsPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        vsPaint.setColor(Color.WHITE);
        vsPaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        vsPaint.setTextSize(32f);
        vsPaint.setTextAlign(Paint.Align.CENTER);
        canvas.drawText("VS", vsCx, vsCy + 11f, vsPaint);

        // 5. Footer Promotion, Google Play Badge & Play Store Link Strip
        RectF footerRect = new RectF(68f, 1030f, CARD_W - 68f, 1284f);
        paint.setAlpha(255);
        paint.setShader(new LinearGradient(
                footerRect.left, footerRect.top, footerRect.right, footerRect.bottom,
                0xCC1E1A3D, 0xCC16132E, Shader.TileMode.CLAMP
        ));
        canvas.drawRoundRect(footerRect, 34f, 34f, paint);
        paint.setShader(null);
        borderPaint.setStrokeWidth(2f);
        borderPaint.setColor(0x447C80FD);
        canvas.drawRoundRect(footerRect, 34f, 34f, borderPaint);

        TextPaint footerTitlePaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        footerTitlePaint.setColor(Color.WHITE);
        footerTitlePaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        footerTitlePaint.setTextSize(32f);
        footerTitlePaint.setTextAlign(Paint.Align.CENTER);
        canvas.drawText(context.getString(R.string.share_card_footer_title), CARD_W * 0.5f, 1082f, footerTitlePaint);

        TextPaint footerSubPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        footerSubPaint.setColor(0xFFB9B5CE);
        footerSubPaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.NORMAL));
        footerSubPaint.setTextSize(22f);
        footerSubPaint.setTextAlign(Paint.Align.CENTER);
        canvas.drawText(context.getString(R.string.share_card_footer_sub), CARD_W * 0.5f, 1118f, footerSubPaint);

        // Google Play Store badge button with 4-color Play triangle icon
        drawGooglePlayBadge(canvas, CARD_W * 0.5f, 1176f);

        TextPaint linkPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        linkPaint.setColor(0xFF9EA2FF);
        linkPaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        linkPaint.setTextSize(19f);
        linkPaint.setTextAlign(Paint.Align.CENTER);
        canvas.drawText(
                "play.google.com/store/apps/details?id=" + context.getPackageName(),
                CARD_W * 0.5f,
                1252f,
                linkPaint
        );

        return bitmap;
    }

    private static String fitSingleLine(@NonNull String text, @NonNull TextPaint paint, float maxWidth) {
        if (paint.measureText(text) <= maxWidth) {
            return text;
        }
        String ellipsis = "…";
        int len = text.length();
        while (len > 1 && paint.measureText(text, 0, len) + paint.measureText(ellipsis) > maxWidth) {
            len--;
        }
        return text.substring(0, len).trim() + ellipsis;
    }

    private static void drawGooglePlayBadge(@NonNull Canvas canvas, float centerX, float centerY) {
        float badgeW = 290f;
        float badgeH = 72f;
        RectF badgeRect = new RectF(
                centerX - badgeW * 0.5f,
                centerY - badgeH * 0.5f,
                centerX + badgeW * 0.5f,
                centerY + badgeH * 0.5f
        );

        Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        bgPaint.setColor(0xFF0E0E17);
        canvas.drawRoundRect(badgeRect, 16f, 16f, bgPaint);

        Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        strokePaint.setStyle(Paint.Style.STROKE);
        strokePaint.setStrokeWidth(2.2f);
        strokePaint.setColor(0xAAFFFFFF);
        canvas.drawRoundRect(badgeRect, 16f, 16f, strokePaint);

        // Draw crisp 4-color Google Play triangle logo
        float iconLeft = badgeRect.left + 26f;
        float iconTop = badgeRect.top + 16f;
        float iconH = 40f;
        float iconW = 36f;
        float iconMidY = iconTop + iconH * 0.5f;
        float splitX = iconLeft + iconW * 0.62f;
        float splitTopY = iconTop + iconH * 0.30f;
        float splitBotY = iconTop + iconH * 0.70f;

        Paint triPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        triPaint.setStyle(Paint.Style.FILL);

        // Blue left segment
        Path blue = new Path();
        blue.moveTo(iconLeft, iconTop);
        blue.lineTo(splitX, iconMidY);
        blue.lineTo(iconLeft, iconTop + iconH);
        blue.close();
        triPaint.setColor(0xFF4285F4);
        canvas.drawPath(blue, triPaint);

        // Green top segment
        Path green = new Path();
        green.moveTo(iconLeft, iconTop);
        green.lineTo(splitX, splitTopY);
        green.lineTo(splitX, iconMidY);
        green.close();
        triPaint.setColor(0xFF34A853);
        canvas.drawPath(green, triPaint);

        // Yellow right tip
        Path yellow = new Path();
        yellow.moveTo(splitX, splitTopY);
        yellow.lineTo(iconLeft + iconW, iconMidY);
        yellow.lineTo(splitX, splitBotY);
        yellow.lineTo(splitX, iconMidY);
        yellow.close();
        triPaint.setColor(0xFFFBBC04);
        canvas.drawPath(yellow, triPaint);

        // Red bottom segment
        Path red = new Path();
        red.moveTo(iconLeft, iconTop + iconH);
        red.lineTo(splitX, iconMidY);
        red.lineTo(splitX, splitBotY);
        red.close();
        triPaint.setColor(0xFFEA4335);
        canvas.drawPath(red, triPaint);

        // Badge Text: "GET IT ON" + "Google Play"
        float textX = iconLeft + iconW + 20f;
        TextPaint smallPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        smallPaint.setColor(0xFFDADCE0);
        smallPaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.NORMAL));
        smallPaint.setTextSize(14f);
        smallPaint.setLetterSpacing(0.06f);
        canvas.drawText("GET IT ON", textX, badgeRect.top + 28f, smallPaint);

        TextPaint mainPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        mainPaint.setColor(Color.WHITE);
        mainPaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        mainPaint.setTextSize(28f);
        canvas.drawText("Google Play", textX, badgeRect.top + 56f, mainPaint);
    }

    private static void drawTeamCard(
            @NonNull Canvas canvas,
            @NonNull RectF rect,
            @NonNull String teamLabel,
            @NonNull String playerNames,
            int score,
            int accentColor,
            boolean isWinner
    ) {
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        if (isWinner) {
            paint.setShader(new LinearGradient(
                    rect.left, rect.top, rect.right, rect.bottom,
                    0xEE2E224A, 0xE61C1536, Shader.TileMode.CLAMP
            ));
        } else {
            paint.setShader(new LinearGradient(
                    rect.left, rect.top, rect.right, rect.bottom,
                    0xD91D1C34, 0xD9131324, Shader.TileMode.CLAMP
            ));
        }
        canvas.drawRoundRect(rect, 38f, 38f, paint);
        paint.setShader(null);

        Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
        stroke.setStyle(Paint.Style.STROKE);
        stroke.setStrokeWidth(isWinner ? 5f : 2.5f);
        stroke.setColor(isWinner ? 0xFFFFD166 : 0x38FFFFFF);
        canvas.drawRoundRect(rect, 38f, 38f, stroke);

        // Top colored accent strip inside card
        paint.setColor(accentColor);
        RectF bar = new RectF(rect.centerX() - 46f, rect.top + 26f, rect.centerX() + 46f, rect.top + 34f);
        canvas.drawRoundRect(bar, 4f, 4f, paint);

        // WINNER pill (bigger & more focusable)
        if (isWinner) {
            RectF winPill = new RectF(rect.centerX() - 118f, rect.top + 52f, rect.centerX() + 118f, rect.top + 110f);
            paint.setColor(0x40FFD166);
            canvas.drawRoundRect(winPill, 29f, 29f, paint);
            stroke.setStrokeWidth(3f);
            stroke.setColor(0xEEFFD166);
            canvas.drawRoundRect(winPill, 29f, 29f, stroke);

            TextPaint winText = new TextPaint(Paint.ANTI_ALIAS_FLAG);
            winText.setColor(0xFFFFD166);
            winText.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
            winText.setTextSize(28f);
            winText.setLetterSpacing(0.10f);
            winText.setTextAlign(Paint.Align.CENTER);
            winText.setShadowLayer(10f, 0f, 0f, 0x66FFD166);
            canvas.drawText("★ WINNER", rect.centerX(), rect.top + 91f, winText);
        }

        // TEAM A / TEAM B label
        TextPaint labelPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        labelPaint.setColor(accentColor);
        labelPaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        labelPaint.setTextSize(28f);
        labelPaint.setLetterSpacing(0.10f);
        labelPaint.setTextAlign(Paint.Align.CENTER);
        canvas.drawText(teamLabel, rect.centerX(), rect.top + 162f, labelPaint);

        // Wrapped player name(s)
        TextPaint namePaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        namePaint.setColor(0xFFECE9FB);
        namePaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        namePaint.setTextSize(34f);

        int maxTextWidth = (int) (rect.width() - 48f);
        StaticLayout layout = StaticLayout.Builder.obtain(
                        playerNames, 0, playerNames.length(), namePaint, maxTextWidth
                )
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .setMaxLines(2)
                .build();

        canvas.save();
        float nameTop = rect.top + 188f;
        canvas.translate(rect.left + 24f, nameTop);
        layout.draw(canvas);
        canvas.restore();

        // Big crisp score number
        TextPaint scorePaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        scorePaint.setColor(isWinner ? 0xFFFFD166 : Color.WHITE);
        scorePaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        scorePaint.setTextSize(162f);
        scorePaint.setTextAlign(Paint.Align.CENTER);
        if (isWinner) {
            scorePaint.setShadowLayer(24f, 0f, 0f, 0x55FFD166);
        }
        canvas.drawText(String.valueOf(score), rect.centerX(), rect.bottom - 58f, scorePaint);
    }

    private static void drawGlow(Canvas canvas, Paint paint, float cx, float cy, float radius, int color) {
        paint.setShader(new RadialGradient(
                cx, cy, radius,
                color, color & 0x00FFFFFF,
                Shader.TileMode.CLAMP
        ));
        canvas.drawCircle(cx, cy, radius, paint);
        paint.setShader(null);
    }

    private static void drawCourtWatermark(Canvas canvas, Paint paint) {
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(2.5f);
        paint.setColor(0x10FFFFFF);

        // Centered subtle badminton court lines
        float l = 120f;
        float r = CARD_W - 120f;
        float t = 496f;
        float b = 1014f;
        canvas.drawRect(l, t, r, b, paint);
        canvas.drawLine(l, (t + b) * 0.5f, r, (t + b) * 0.5f, paint);
        canvas.drawLine((l + r) * 0.5f, t, (l + r) * 0.5f, b, paint);
        paint.setStyle(Paint.Style.FILL);
    }

    @Nullable
    private static Bitmap loadAppLogoBitmap(@NonNull Context context, int sizePx) {
        try {
            Drawable drawable = ContextCompat.getDrawable(context, R.mipmap.main_logo);
            if (drawable == null) {
                drawable = context.getPackageManager().getApplicationIcon(context.getPackageName());
            }
            Bitmap bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888);
            Canvas c = new Canvas(bmp);
            drawable.setBounds(0, 0, sizePx, sizePx);
            drawable.draw(c);
            return bmp;
        } catch (Exception e) {
            return null;
        }
    }
}
