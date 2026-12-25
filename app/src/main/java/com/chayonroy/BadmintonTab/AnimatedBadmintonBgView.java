package com.chayonroy.BadmintonTab;

import android.content.Context;
import android.content.res.TypedArray;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.os.SystemClock;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.Random;

/**
 * Lightweight 60fps custom Canvas view that renders a unique, theme-matched,
 * animated badminton background for each activity in the app.
 */
public class AnimatedBadmintonBgView extends View {
    public static final int SCENE_HOME = 0;
    public static final int SCENE_CHOICE = 1;
    public static final int SCENE_SINGLE_FORM = 2;
    public static final int SCENE_DOUBLES_FORM = 3;
    public static final int SCENE_INTL_FORM = 4;
    public static final int SCENE_SINGLES_MATCH = 5;
    public static final int SCENE_DOUBLES_MATCH = 6;
    public static final int SCENE_INTL_MATCH = 7;
    public static final int SCENE_VICTORY = 8;

    private int scene = SCENE_HOME;
    private boolean animating = false;
    private long startTimeMs = 0L;

    private int widthPx = 0;
    private int heightPx = 0;

    private LinearGradient bgGradient;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path shuttlePath = new Path();

    private Particle[] particles;
    private Shuttle[] shuttles;
    private Confetti[] confetti;

    private static class Particle {
        float x, y, r, speedY, driftAmp, driftFreq, phase, alpha;
        int color;
    }

    private static class Shuttle {
        float x, y, speedX, speedY, scale, rotation, phase;
        int alpha;
        int accent;
    }

    private static class Confetti {
        float x, y, w, h, speedY, swayAmp, swayFreq, rot, rotSpeed, phase;
        int color;
    }

    public AnimatedBadmintonBgView(Context context) {
        this(context, null);
    }

    public AnimatedBadmintonBgView(Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public AnimatedBadmintonBgView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        if (attrs != null) {
            TypedArray a = context.obtainStyledAttributes(attrs, R.styleable.AnimatedBadmintonBgView);
            scene = a.getInt(R.styleable.AnimatedBadmintonBgView_bgScene, SCENE_HOME);
            a.recycle();
        }
        linePaint.setStyle(Paint.Style.STROKE);
        initElements();
    }

    public void setScene(int scene) {
        this.scene = scene;
        rebuildGradient();
        initElements();
        invalidate();
    }

    private void initElements() {
        Random rng = new Random(1000L + scene * 37L);

        int pCount;
        int sCount;
        int[] pColors;
        int shuttleAccent;

        switch (scene) {
            case SCENE_CHOICE:
                pCount = 24;
                sCount = 4;
                pColors = new int[]{0xFF4FC3F7, 0xFF7C80FD, 0xFFFFFFFF};
                shuttleAccent = 0xFF4FC3F7;
                break;
            case SCENE_SINGLE_FORM:
                pCount = 26;
                sCount = 3;
                pColors = new int[]{0xFF7C80FD, 0xFFBB86FC, 0xFFF65151};
                shuttleAccent = 0xFFBB86FC;
                break;
            case SCENE_DOUBLES_FORM:
                pCount = 24;
                sCount = 4;
                pColors = new int[]{0xFF26D07C, 0xFF7C80FD, 0xFF03DAC5};
                shuttleAccent = 0xFF26D07C;
                break;
            case SCENE_INTL_FORM:
                pCount = 30;
                sCount = 4;
                pColors = new int[]{0xFFFFC857, 0xFF7C80FD, 0xFFCE93D8};
                shuttleAccent = 0xFFFFC857;
                break;
            case SCENE_SINGLES_MATCH:
                pCount = 16;
                sCount = 2;
                pColors = new int[]{0xFF7C80FD, 0xFF26D07C};
                shuttleAccent = 0xFF7C80FD;
                break;
            case SCENE_DOUBLES_MATCH:
                pCount = 18;
                sCount = 2;
                pColors = new int[]{0xFF26D07C, 0xFF03DAC5};
                shuttleAccent = 0xFF26D07C;
                break;
            case SCENE_INTL_MATCH:
                pCount = 20;
                sCount = 2;
                pColors = new int[]{0xFF7C80FD, 0xFF9C27B0, 0xFFFFC857};
                shuttleAccent = 0xFFFFC857;
                break;
            case SCENE_VICTORY:
                pCount = 28;
                sCount = 3;
                pColors = new int[]{0xFFFFD166, 0xFF7C80FD, 0xFFF65151, 0xFF06D6A0};
                shuttleAccent = 0xFFFFD166;
                break;
            case SCENE_HOME:
            default:
                pCount = 26;
                sCount = 4;
                pColors = new int[]{0xFF7C80FD, 0xFF9C27B0, 0xFFFFFFFF};
                shuttleAccent = 0xFF7C80FD;
                break;
        }

        particles = new Particle[pCount];
        for (int i = 0; i < pCount; i++) {
            Particle p = new Particle();
            p.x = rng.nextFloat();
            p.y = rng.nextFloat();
            p.r = 2.0f + rng.nextFloat() * 4.5f;
            p.speedY = 0.012f + rng.nextFloat() * 0.032f;
            p.driftAmp = 0.01f + rng.nextFloat() * 0.025f;
            p.driftFreq = 0.35f + rng.nextFloat() * 0.65f;
            p.phase = rng.nextFloat() * 6.283f;
            p.alpha = isMatchScene() ? (0.12f + rng.nextFloat() * 0.16f) : (0.18f + rng.nextFloat() * 0.32f);
            p.color = pColors[rng.nextInt(pColors.length)];
            particles[i] = p;
        }

        shuttles = new Shuttle[sCount];
        for (int i = 0; i < sCount; i++) {
            Shuttle s = new Shuttle();
            s.x = rng.nextFloat();
            s.y = 0.12f + rng.nextFloat() * 0.76f;
            s.speedX = (rng.nextBoolean() ? 1f : -1f) * (0.032f + rng.nextFloat() * 0.03f);
            s.speedY = 0.01f + rng.nextFloat() * 0.012f;
            s.scale = 0.75f + rng.nextFloat() * 0.55f;
            s.rotation = s.speedX > 0 ? 55f : -55f;
            s.phase = rng.nextFloat() * 6.283f;
            s.alpha = isMatchScene() ? 34 : 62;
            s.accent = shuttleAccent;
            shuttles[i] = s;
        }

        if (scene == SCENE_VICTORY) {
            int[] cColors = new int[]{0xFFFFD166, 0xFF7C80FD, 0xFF9C27B0, 0xFFF65151, 0xFF06D6A0, 0xFFFFFFFF};
            confetti = new Confetti[34];
            for (int i = 0; i < confetti.length; i++) {
                Confetti c = new Confetti();
                c.x = rng.nextFloat();
                c.y = rng.nextFloat();
                c.w = 8f + rng.nextFloat() * 9f;
                c.h = 4f + rng.nextFloat() * 5f;
                c.speedY = 0.06f + rng.nextFloat() * 0.09f;
                c.swayAmp = 0.015f + rng.nextFloat() * 0.025f;
                c.swayFreq = 0.7f + rng.nextFloat() * 1.1f;
                c.rot = rng.nextFloat() * 360f;
                c.rotSpeed = (rng.nextBoolean() ? 1f : -1f) * (50f + rng.nextFloat() * 110f);
                c.phase = rng.nextFloat() * 6.283f;
                c.color = cColors[rng.nextInt(cColors.length)];
                confetti[i] = c;
            }
        } else {
            confetti = null;
        }
    }

    private boolean isMatchScene() {
        return scene == SCENE_SINGLES_MATCH || scene == SCENE_DOUBLES_MATCH || scene == SCENE_INTL_MATCH;
    }

    private void rebuildGradient() {
        if (widthPx <= 0 || heightPx <= 0) {
            return;
        }
        int c0, c1, c2;
        switch (scene) {
            case SCENE_CHOICE:
                c0 = Color.parseColor("#061629");
                c1 = Color.parseColor("#0C2847");
                c2 = Color.parseColor("#0E1428");
                break;
            case SCENE_SINGLE_FORM:
                c0 = Color.parseColor("#110D24");
                c1 = Color.parseColor("#211640");
                c2 = Color.parseColor("#0F0E19");
                break;
            case SCENE_DOUBLES_FORM:
                c0 = Color.parseColor("#091914");
                c1 = Color.parseColor("#112D24");
                c2 = Color.parseColor("#0B111C");
                break;
            case SCENE_INTL_FORM:
                c0 = Color.parseColor("#120C24");
                c1 = Color.parseColor("#24143E");
                c2 = Color.parseColor("#10172B");
                break;
            case SCENE_SINGLES_MATCH:
                c0 = Color.parseColor("#0B0C14");
                c1 = Color.parseColor("#121626");
                c2 = Color.parseColor("#0A0D10");
                break;
            case SCENE_DOUBLES_MATCH:
                c0 = Color.parseColor("#09110E");
                c1 = Color.parseColor("#0F2019");
                c2 = Color.parseColor("#0A0C12");
                break;
            case SCENE_INTL_MATCH:
                c0 = Color.parseColor("#0C0A18");
                c1 = Color.parseColor("#191330");
                c2 = Color.parseColor("#0B0E18");
                break;
            case SCENE_VICTORY:
                c0 = Color.parseColor("#180C2E");
                c1 = Color.parseColor("#2B1447");
                c2 = Color.parseColor("#120C22");
                break;
            case SCENE_HOME:
            default:
                c0 = Color.parseColor("#0C0B14");
                c1 = Color.parseColor("#1B1633");
                c2 = Color.parseColor("#0E101E");
                break;
        }
        bgGradient = new LinearGradient(
                0f, 0f, widthPx * 0.85f, heightPx,
                new int[]{c0, c1, c2},
                new float[]{0f, 0.52f, 1f},
                Shader.TileMode.CLAMP
        );
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        widthPx = w;
        heightPx = h;
        rebuildGradient();
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        if (startTimeMs == 0L) {
            startTimeMs = SystemClock.uptimeMillis();
        }
        animating = getVisibility() == VISIBLE;
        if (animating) {
            postInvalidateOnAnimation();
        }
    }

    @Override
    protected void onWindowVisibilityChanged(int visibility) {
        super.onWindowVisibilityChanged(visibility);
        animating = (visibility == VISIBLE && getVisibility() == VISIBLE);
        if (animating) {
            postInvalidateOnAnimation();
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        animating = false;
        super.onDetachedFromWindow();
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        if (widthPx <= 0 || heightPx <= 0) {
            return;
        }
        float t = (SystemClock.uptimeMillis() - startTimeMs) / 1000f;

        // 1. Base gradient backdrop
        paint.setShader(bgGradient);
        paint.setStyle(Paint.Style.FILL);
        canvas.drawRect(0f, 0f, widthPx, heightPx, paint);
        paint.setShader(null);

        // 2. Scene-specific ambient arena glows & court geometry
        switch (scene) {
            case SCENE_HOME:
                drawGlowOrb(canvas, widthPx * (0.22f + 0.06f * sin(t * 0.35f)), heightPx * 0.22f, minDim() * 0.62f, 0x3C7C80FD);
                drawGlowOrb(canvas, widthPx * (0.78f - 0.06f * cos(t * 0.28f)), heightPx * 0.28f, minDim() * 0.56f, 0x349C27B0);
                drawSpotlights(canvas, t, 0x1A7C80FD, 0x169C27B0);
                drawHomeArenaRally(canvas, t);
                break;

            case SCENE_CHOICE:
                drawGlowOrb(canvas, widthPx * (0.25f + 0.09f * sin(t * 0.4f)), heightPx * 0.30f, minDim() * 0.56f, 0x384FC3F7);
                drawGlowOrb(canvas, widthPx * (0.78f - 0.08f * sin(t * 0.33f)), heightPx * 0.74f, minDim() * 0.56f, 0x337C80FD);
                drawNetWave(canvas, t, 0x22FFFFFF);
                drawArcTrails(canvas, t, 0x334FC3F7, 0x2E9C27B0);
                break;

            case SCENE_SINGLE_FORM:
                drawGlowOrb(canvas, widthPx * 0.22f, heightPx * (0.28f + 0.06f * sin(t * 0.42f)), minDim() * 0.50f, 0x307C80FD);
                drawGlowOrb(canvas, widthPx * 0.78f, heightPx * (0.70f - 0.06f * sin(t * 0.42f)), minDim() * 0.50f, 0x28F65151);
                drawPulsingRings(canvas, widthPx * 0.5f, heightPx * 0.46f, t, 0x22BB86FC);
                break;

            case SCENE_DOUBLES_FORM:
                drawGlowOrb(canvas, widthPx * (0.18f + 0.06f * cos(t * 0.3f)), heightPx * 0.25f, minDim() * 0.52f, 0x3026D07C);
                drawGlowOrb(canvas, widthPx * (0.82f - 0.06f * cos(t * 0.3f)), heightPx * 0.76f, minDim() * 0.52f, 0x2C7C80FD);
                drawBlueprintCourtLines(canvas, t, 0x1E26D07C);
                break;

            case SCENE_INTL_FORM:
                drawGlowOrb(canvas, widthPx * (0.50f + 0.14f * sin(t * 0.25f)), heightPx * 0.22f, minDim() * 0.58f, 0x32FFC857);
                drawGlowOrb(canvas, widthPx * (0.32f - 0.10f * cos(t * 0.29f)), heightPx * 0.78f, minDim() * 0.55f, 0x309C27B0);
                drawChampionshipRing(canvas, widthPx * 0.5f, heightPx * 0.5f, t, 0x24FFC857);
                drawSpotlights(canvas, t, 0x14FFC857, 0x147C80FD);
                break;

            case SCENE_SINGLES_MATCH:
                drawGlowOrb(canvas, widthPx * 0.08f, heightPx * (0.5f + 0.12f * sin(t * 0.35f)), minDim() * 0.65f, 0x287C80FD);
                drawGlowOrb(canvas, widthPx * 0.92f, heightPx * (0.5f - 0.12f * sin(t * 0.35f)), minDim() * 0.65f, 0x24F65151);
                drawSpotlights(canvas, t * 0.6f, 0x0E7C80FD, 0x0CFFFFFF);
                break;

            case SCENE_DOUBLES_MATCH:
                drawGlowOrb(canvas, widthPx * 0.10f, heightPx * (0.48f + 0.1f * cos(t * 0.32f)), minDim() * 0.65f, 0x2A26D07C);
                drawGlowOrb(canvas, widthPx * 0.90f, heightPx * (0.52f - 0.1f * cos(t * 0.32f)), minDim() * 0.65f, 0x2403DAC5);
                drawSubtleSideLines(canvas, t, 0x1626D07C);
                break;

            case SCENE_INTL_MATCH:
                drawGlowOrb(canvas, widthPx * (0.14f + 0.05f * sin(t * 0.28f)), heightPx * 0.45f, minDim() * 0.62f, 0x287C80FD);
                drawGlowOrb(canvas, widthPx * (0.86f - 0.05f * sin(t * 0.28f)), heightPx * 0.55f, minDim() * 0.62f, 0x289C27B0);
                drawSpotlights(canvas, t * 0.55f, 0x10FFC857, 0x107C80FD);
                break;

            case SCENE_VICTORY:
                drawGlowOrb(canvas, widthPx * (0.28f + 0.10f * sin(t * 0.45f)), heightPx * 0.35f, minDim() * 0.62f, 0x40FFD166);
                drawGlowOrb(canvas, widthPx * (0.72f - 0.10f * sin(t * 0.45f)), heightPx * 0.35f, minDim() * 0.62f, 0x3C9C27B0);
                drawSpotlights(canvas, t * 0.9f, 0x1CFFD166, 0x187C80FD);
                drawVictoryRays(canvas, widthPx * 0.5f, heightPx * 0.45f, t);
                break;
        }

        // 3. Drifting bokeh / energy particles
        drawParticles(canvas, t);

        // 4. Gently flying badminton shuttlecocks
        drawShuttles(canvas, t);

        // 5. Confetti shower for victory screen
        if (confetti != null) {
            drawConfetti(canvas, t);
        }

        if (animating) {
            postInvalidateOnAnimation();
        }
    }

    private float minDim() {
        return Math.min(widthPx, heightPx);
    }

    private float sin(float x) {
        return (float) Math.sin(x);
    }

    private float cos(float x) {
        return (float) Math.cos(x);
    }

    private void drawGlowOrb(Canvas canvas, float cx, float cy, float radius, int color) {
        if (radius <= 0f) return;
        RadialGradient rg = new RadialGradient(
                cx, cy, radius,
                new int[]{color, color & 0x00FFFFFF},
                new float[]{0f, 1f},
                Shader.TileMode.CLAMP
        );
        paint.setShader(rg);
        canvas.drawCircle(cx, cy, radius, paint);
        paint.setShader(null);
    }

    private void drawSpotlights(Canvas canvas, float t, int colorA, int colorB) {
        float angleA = -24f + sin(t * 0.42f) * 14f;
        float angleB = 24f + cos(t * 0.36f) * 14f;
        drawBeam(canvas, widthPx * 0.18f, -heightPx * 0.08f, angleA, colorA);
        drawBeam(canvas, widthPx * 0.82f, -heightPx * 0.08f, angleB, colorB);
    }

    private void drawBeam(Canvas canvas, float originX, float originY, float angleDeg, int color) {
        canvas.save();
        canvas.translate(originX, originY);
        canvas.rotate(angleDeg);
        float beamLen = Math.max(widthPx, heightPx) * 1.25f;
        float topW = minDim() * 0.06f;
        float botW = minDim() * 0.34f;
        Path p = new Path();
        p.moveTo(-topW, 0f);
        p.lineTo(topW, 0f);
        p.lineTo(botW, beamLen);
        p.lineTo(-botW, beamLen);
        p.close();
        paint.setShader(new LinearGradient(0f, 0f, 0f, beamLen, color, color & 0x00FFFFFF, Shader.TileMode.CLAMP));
        canvas.drawPath(p, paint);
        paint.setShader(null);
        canvas.restore();
    }

    private void drawNetWave(Canvas canvas, float t, int color) {
        linePaint.setColor(color);
        linePaint.setStrokeWidth(1.6f);
        float midY = heightPx * 0.50f;
        float netH = minDim() * 0.16f;
        for (int row = -2; row <= 2; row++) {
            Path wave = new Path();
            float baseY = midY + row * (netH / 4f);
            for (int x = 0; x <= widthPx; x += 28) {
                float y = baseY + sin(t * 0.8f + x * 0.008f + row * 0.4f) * 10f;
                if (x == 0) wave.moveTo(x, y);
                else wave.lineTo(x, y);
            }
            canvas.drawPath(wave, linePaint);
        }
    }

    private void drawArcTrails(Canvas canvas, float t, int colorA, int colorB) {
        linePaint.setStrokeWidth(2.6f);
        Path p1 = new Path();
        float prog1 = (t * 0.25f) % 1f;
        p1.moveTo(-widthPx * 0.1f, heightPx * 0.72f);
        p1.quadTo(widthPx * 0.5f, heightPx * (0.14f + 0.05f * sin(t)), widthPx * 1.1f, heightPx * 0.68f);
        linePaint.setColor(colorA);
        linePaint.setAlpha((int) (40 + 30 * sin(prog1 * 6.283f)));
        canvas.drawPath(p1, linePaint);

        Path p2 = new Path();
        p2.moveTo(widthPx * 1.1f, heightPx * 0.32f);
        p2.quadTo(widthPx * 0.5f, heightPx * (0.85f - 0.05f * cos(t)), -widthPx * 0.1f, heightPx * 0.36f);
        linePaint.setColor(colorB);
        linePaint.setAlpha((int) (40 + 30 * cos(prog1 * 6.283f)));
        canvas.drawPath(p2, linePaint);
    }

    private void drawPulsingRings(Canvas canvas, float cx, float cy, float t, int color) {
        linePaint.setStrokeWidth(2.2f);
        float maxR = minDim() * 0.68f;
        for (int i = 0; i < 4; i++) {
            float p = ((t * 0.18f) + i * 0.25f) % 1f;
            float r = maxR * p;
            int alpha = (int) (Color.alpha(color) * (1f - p));
            linePaint.setColor((color & 0x00FFFFFF) | (alpha << 24));
            canvas.drawCircle(cx, cy, r, linePaint);
        }
    }

    private void drawBlueprintCourtLines(Canvas canvas, float t, int color) {
        linePaint.setColor(color);
        linePaint.setStrokeWidth(2.4f);
        float padX = widthPx * 0.08f;
        float padY = heightPx * 0.10f;
        float drift = sin(t * 0.3f) * 8f;
        canvas.drawRect(padX, padY + drift, widthPx - padX, heightPx - padY + drift, linePaint);
        canvas.drawLine(widthPx * 0.5f, padY + drift, widthPx * 0.5f, heightPx - padY + drift, linePaint);
        canvas.drawLine(padX, heightPx * 0.5f + drift, widthPx - padX, heightPx * 0.5f + drift, linePaint);
        canvas.drawRect(padX * 1.45f, padY * 1.35f + drift, widthPx - padX * 1.45f, heightPx - padY * 1.35f + drift, linePaint);
    }

    private void drawChampionshipRing(Canvas canvas, float cx, float cy, float t, int color) {
        linePaint.setStrokeWidth(2.2f);
        linePaint.setColor(color);
        float r = minDim() * 0.42f;
        canvas.save();
        canvas.translate(cx, cy);
        canvas.rotate(t * 9f);
        for (int i = 0; i < 12; i++) {
            float start = i * 30f;
            canvas.drawArc(-r, -r, r, r, start, 16f, false, linePaint);
        }
        canvas.rotate(-t * 16f);
        float r2 = r * 1.18f;
        linePaint.setColor(0x1E7C80FD);
        for (int i = 0; i < 8; i++) {
            canvas.drawArc(-r2, -r2, r2, r2, i * 45f, 24f, false, linePaint);
        }
        canvas.restore();
    }

    private void drawSubtleSideLines(Canvas canvas, float t, int color) {
        linePaint.setColor(color);
        linePaint.setStrokeWidth(2f);
        float pulse = 0.65f + 0.35f * sin(t * 0.9f);
        linePaint.setAlpha((int) (Color.alpha(color) * pulse));
        float m = 18f;
        canvas.drawLine(m, heightPx * 0.18f, m, heightPx * 0.82f, linePaint);
        canvas.drawLine(widthPx - m, heightPx * 0.18f, widthPx - m, heightPx * 0.82f, linePaint);
    }

    private void drawVictoryRays(Canvas canvas, float cx, float cy, float t) {
        canvas.save();
        canvas.translate(cx, cy);
        canvas.rotate(t * 6f);
        float rayLen = Math.max(widthPx, heightPx);
        paint.setColor(0x0DFFD166);
        for (int i = 0; i < 10; i++) {
            canvas.rotate(36f);
            Path ray = new Path();
            ray.moveTo(0f, 0f);
            ray.lineTo(-rayLen * 0.11f, -rayLen);
            ray.lineTo(rayLen * 0.11f, -rayLen);
            ray.close();
            canvas.drawPath(ray, paint);
        }
        canvas.restore();
    }

    private void drawParticles(Canvas canvas, float t) {
        paint.setStyle(Paint.Style.FILL);
        float density = getResources().getDisplayMetrics().density;
        for (Particle p : particles) {
            float py = ((p.y - t * p.speedY) % 1f + 1f) % 1f;
            float px = p.x + sin(t * p.driftFreq + p.phase) * p.driftAmp;
            int alpha = (int) (255 * p.alpha * (0.55f + 0.45f * sin(t * 1.4f + p.phase)));
            paint.setColor((p.color & 0x00FFFFFF) | (alpha << 24));
            canvas.drawCircle(px * widthPx, py * heightPx, p.r * density * 0.6f, paint);
        }
    }

    private void drawShuttles(Canvas canvas, float t) {
        float density = getResources().getDisplayMetrics().density;
        for (Shuttle s : shuttles) {
            float px = ((s.x + t * s.speedX) % 1.24f + 1.24f) % 1.24f - 0.12f;
            float py = s.y + sin(t * 0.85f + s.phase) * 0.06f;
            float cx = px * widthPx;
            float cy = py * heightPx;
            float sz = 16f * density * s.scale;
            float tilt = s.rotation + sin(t * 1.1f + s.phase) * 14f;

            canvas.save();
            canvas.translate(cx, cy);
            canvas.rotate(tilt);

            // Skirt (feathers)
            shuttlePath.reset();
            shuttlePath.moveTo(-sz * 0.65f, -sz * 0.9f);
            shuttlePath.lineTo(sz * 0.65f, -sz * 0.9f);
            shuttlePath.lineTo(sz * 0.24f, sz * 0.35f);
            shuttlePath.lineTo(-sz * 0.24f, sz * 0.35f);
            shuttlePath.close();

            paint.setStyle(Paint.Style.FILL);
            paint.setColor((0x00FFFFFF) | (s.alpha << 24));
            canvas.drawPath(shuttlePath, paint);

            // Subtle feather ribs
            linePaint.setStrokeWidth(Math.max(1f, density * 0.7f));
            linePaint.setColor((s.accent & 0x00FFFFFF) | ((s.alpha + 25) << 24));
            canvas.drawLine(-sz * 0.33f, -sz * 0.9f, -sz * 0.12f, sz * 0.35f, linePaint);
            canvas.drawLine(0f, -sz * 0.9f, 0f, sz * 0.35f, linePaint);
            canvas.drawLine(sz * 0.33f, -sz * 0.9f, sz * 0.12f, sz * 0.35f, linePaint);
            canvas.drawLine(-sz * 0.50f, -sz * 0.35f, sz * 0.50f, -sz * 0.35f, linePaint);

            // Cork base
            paint.setColor((s.accent & 0x00FFFFFF) | ((s.alpha + 40) << 24));
            canvas.drawCircle(0f, sz * 0.42f, sz * 0.25f, paint);

            canvas.restore();
        }
    }

    private void drawConfetti(Canvas canvas, float t) {
        paint.setStyle(Paint.Style.FILL);
        float density = getResources().getDisplayMetrics().density;
        for (Confetti c : confetti) {
            float py = ((c.y + t * c.speedY) % 1.15f) - 0.08f;
            float px = c.x + sin(t * c.swayFreq + c.phase) * c.swayAmp;
            canvas.save();
            canvas.translate(px * widthPx, py * heightPx);
            canvas.rotate(c.rot + t * c.rotSpeed);
            paint.setColor((c.color & 0x00FFFFFF) | (0xCC << 24));
            float hw = c.w * density * 0.45f;
            float hh = c.h * density * 0.45f;
            canvas.drawRoundRect(-hw, -hh, hw, hh, 3f, 3f, paint);
            canvas.restore();
        }
    }

    private float[] projectCourt(float u, float v, float cx, float farY, float nearY,
                                 float farHalfW, float nearHalfW) {
        // u in [-1, 1] (left back to right back), v in [0, 1] (far sideline to near sideline)
        float y = farY + (nearY - farY) * v;
        float halfW = farHalfW + (nearHalfW - farHalfW) * v;
        return new float[]{cx + u * halfW, y};
    }

    private void drawCourtSeg(Canvas canvas, float u1, float v1, float u2, float v2,
                              float cx, float farY, float nearY, float farHalfW, float nearHalfW) {
        float[] a = projectCourt(u1, v1, cx, farY, nearY, farHalfW, nearHalfW);
        float[] b = projectCourt(u2, v2, cx, farY, nearY, farHalfW, nearHalfW);
        canvas.drawLine(a[0], a[1], b[0], b[1], linePaint);
    }

    private void drawHomeArenaRally(Canvas canvas, float t) {
        float floorY = heightPx * 0.945f;
        float farY = heightPx * 0.805f;
        float cx = widthPx * 0.5f;
        float courtNearHalfW = widthPx * 0.455f;
        float courtFarHalfW = widthPx * 0.345f;

        // Ambient arena glow under the court
        drawGlowOrb(canvas, cx, (floorY + farY) * 0.5f, minDim() * 0.68f, 0x3A06D6A0);

        // 1. Outer arena surround mat (slightly larger dark green apron like BWF TV broadcasts)
        float matFarY = farY - (floorY - farY) * 0.14f;
        float matNearY = floorY + (floorY - farY) * 0.14f;
        float matFarHalfW = courtFarHalfW * 1.11f;
        float matNearHalfW = courtNearHalfW * 1.09f;
        Path mat = new Path();
        mat.moveTo(cx - matFarHalfW, matFarY);
        mat.lineTo(cx + matFarHalfW, matFarY);
        mat.lineTo(cx + matNearHalfW, matNearY);
        mat.lineTo(cx - matNearHalfW, matNearY);
        mat.close();
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0x66022B08);
        canvas.drawPath(mat, paint);

        // 2. Main emerald badminton court turf (gradient for stadium depth)
        Path turf = new Path();
        turf.moveTo(cx - courtFarHalfW, farY);
        turf.lineTo(cx + courtFarHalfW, farY);
        turf.lineTo(cx + courtNearHalfW, floorY);
        turf.lineTo(cx - courtNearHalfW, floorY);
        turf.close();
        paint.setShader(new LinearGradient(
                0f, farY, 0f, floorY,
                new int[]{0xC8036B14, 0xD8047A18, 0xE0035C0E},
                new float[]{0f, 0.5f, 1f},
                Shader.TileMode.CLAMP
        ));
        canvas.drawPath(turf, paint);
        paint.setShader(null);

        // 3. Subtle center shadow under the net
        float[] nFar = projectCourt(0f, 0f, cx, farY, floorY, courtFarHalfW, courtNearHalfW);
        float[] nNear = projectCourt(0f, 1f, cx, farY, floorY, courtFarHalfW, courtNearHalfW);
        linePaint.setStrokeCap(Paint.Cap.BUTT);
        linePaint.setStrokeWidth(Math.max(5f, minDim() * 0.016f));
        linePaint.setColor(0x40000000);
        canvas.drawLine(nFar[0], nFar[1], nNear[0], nNear[1], linePaint);

        // 4. REAL BWF COURT LINES (accurate proportions!)
        float mainStroke = Math.max(2.2f, minDim() * 0.0052f);
        float innerStroke = Math.max(1.7f, minDim() * 0.0038f);
        linePaint.setColor(0xEEFFFFFF);

        // Outer doubles boundary
        linePaint.setStrokeWidth(mainStroke);
        canvas.drawPath(turf, linePaint);

        // Inner horizontal SINGLES sidelines (BWF ratio: 0.46m / 6.1m ≈ 0.085)
        linePaint.setStrokeWidth(innerStroke);
        drawCourtSeg(canvas, -1f, 0.088f, 1f, 0.088f, cx, farY, floorY, courtFarHalfW, courtNearHalfW);
        drawCourtSeg(canvas, -1f, 0.912f, 1f, 0.912f, cx, farY, floorY, courtFarHalfW, courtNearHalfW);

        // Rear doubles long-service lines (BWF ratio: 0.76m / 6.7m ≈ 0.114 -> u = ±0.886)
        drawCourtSeg(canvas, -0.886f, 0f, -0.886f, 1f, cx, farY, floorY, courtFarHalfW, courtNearHalfW);
        drawCourtSeg(canvas, 0.886f, 0f, 0.886f, 1f, cx, farY, floorY, courtFarHalfW, courtNearHalfW);

        // Short service lines (BWF ratio: 1.98m / 6.7m ≈ 0.295 -> u = ±0.295)
        linePaint.setStrokeWidth(mainStroke);
        drawCourtSeg(canvas, -0.295f, 0f, -0.295f, 1f, cx, farY, floorY, courtFarHalfW, courtNearHalfW);
        drawCourtSeg(canvas, 0.295f, 0f, 0.295f, 1f, cx, farY, floorY, courtFarHalfW, courtNearHalfW);

        // Center dividing lines (from short service line to back boundary on each half)
        linePaint.setStrokeWidth(innerStroke);
        drawCourtSeg(canvas, -1f, 0.50f, -0.295f, 0.50f, cx, farY, floorY, courtFarHalfW, courtNearHalfW);
        drawCourtSeg(canvas, 0.295f, 0.50f, 1f, 0.50f, cx, farY, floorY, courtFarHalfW, courtNearHalfW);

        // 5. Realistic 3D perspective net spanning from far post (v=0) to near post (v=1)
        float postHFar = minDim() * 0.105f;
        float postHNear = minDim() * 0.132f;
        float netBottomRatio = 0.50f; // Net hangs from top to half height (authentic badminton net!)
        float netTopFarY = nFar[1] - postHFar;
        float netBotFarY = nFar[1] - postHFar * (1f - netBottomRatio);
        float netTopNearY = nNear[1] - postHNear;
        float netBotNearY = nNear[1] - postHNear * (1f - netBottomRatio);

        // Translucent net mesh panel
        Path netPanel = new Path();
        netPanel.moveTo(nFar[0], netTopFarY);
        netPanel.lineTo(nNear[0], netTopNearY);
        netPanel.lineTo(nNear[0], netBotNearY);
        netPanel.lineTo(nFar[0], netBotFarY);
        netPanel.close();
        paint.setColor(0x4512121A);
        canvas.drawPath(netPanel, paint);

        // Mesh grid lines
        linePaint.setStrokeWidth(Math.max(1f, minDim() * 0.0018f));
        linePaint.setColor(0x66DDE1FF);
        for (int i = 1; i <= 4; i++) {
            float r = i / 5f;
            float yF = netTopFarY + (netBotFarY - netTopFarY) * r;
            float yN = netTopNearY + (netBotNearY - netTopNearY) * r;
            canvas.drawLine(nFar[0], yF, nNear[0], yN, linePaint);
        }
        for (int i = 1; i <= 7; i++) {
            float r = i / 8f;
            float mx = nFar[0] + (nNear[0] - nFar[0]) * r;
            float myTop = netTopFarY + (netTopNearY - netTopFarY) * r;
            float myBot = netBotFarY + (netBotNearY - netBotFarY) * r;
            canvas.drawLine(mx, myTop, mx, myBot, linePaint);
        }

        // Crisp white net top tape
        linePaint.setColor(0xFFFFFFFF);
        linePaint.setStrokeWidth(Math.max(3f, minDim() * 0.0068f));
        canvas.drawLine(nFar[0], netTopFarY, nNear[0], netTopNearY, linePaint);

        // Thin vertical posts at far and near sidelines
        linePaint.setColor(0xFFD0D4E6);
        linePaint.setStrokeWidth(Math.max(2.5f, minDim() * 0.0052f));
        canvas.drawLine(nFar[0], netTopFarY, nFar[0], nFar[1], linePaint);
        canvas.drawLine(nNear[0], netTopNearY, nNear[0], nNear[1], linePaint);

        // Rally cycle: 4 shots over 6.4s (Clear -> Drop -> Lift -> Jump Smash!)
        float cycle = 6.4f;
        float u = (t % cycle) / cycle;
        float phase;
        float startX, startY, peakY, endX, endY;
        boolean isSmash = false;
        float leftJump = 0f, rightJump = 0f;
        float leftSwing = 0f, rightSwing = 0f;

        float midY = (farY + floorY) * 0.5f;
        float leftBaseX = cx - widthPx * 0.27f;
        float rightBaseX = cx + widthPx * 0.27f;
        float playerBaseY = midY + (floorY - midY) * 0.14f;
        float hitHeight = minDim() * 0.155f;

        if (u < 0.28f) {
            phase = u / 0.28f;
            startX = leftBaseX;
            startY = playerBaseY - hitHeight;
            endX = rightBaseX;
            endY = playerBaseY - hitHeight * 1.35f;
            peakY = heightPx * 0.18f;
            leftSwing = Math.max(0f, 1f - phase * 3.5f);
        } else if (u < 0.56f) {
            phase = (u - 0.28f) / 0.28f;
            startX = rightBaseX;
            startY = playerBaseY - hitHeight * 1.35f;
            endX = cx - widthPx * 0.16f;
            endY = playerBaseY - hitHeight * 0.7f;
            peakY = heightPx * 0.34f;
            rightSwing = Math.max(0f, 1f - phase * 3.5f);
        } else if (u < 0.80f) {
            phase = (u - 0.56f) / 0.24f;
            startX = cx - widthPx * 0.16f;
            startY = playerBaseY - hitHeight * 0.7f;
            endX = rightBaseX - widthPx * 0.03f;
            endY = playerBaseY - minDim() * 0.28f;
            peakY = heightPx * 0.14f;
            leftSwing = Math.max(0f, 1f - phase * 3.5f);
            if (phase > 0.55f) {
                rightJump = (phase - 0.55f) / 0.45f;
            }
        } else {
            phase = (u - 0.80f) / 0.20f;
            isSmash = true;
            startX = rightBaseX - widthPx * 0.03f;
            startY = playerBaseY - minDim() * 0.28f;
            endX = leftBaseX - widthPx * 0.03f;
            endY = floorY - minDim() * 0.03f;
            peakY = startY - minDim() * 0.02f;
            rightJump = Math.max(0f, 1f - phase * 1.9f);
            rightSwing = Math.max(0f, 1f - phase * 2.8f);
        }

        float leftX = leftBaseX + (u >= 0.40f && u < 0.72f ? widthPx * 0.11f * sin((u - 0.40f) * 9.8f) : 0f);
        float rightX = rightBaseX - (u >= 0.72f ? widthPx * 0.03f : 0f);
        float leftY = playerBaseY - leftJump * minDim() * 0.10f;
        float rightY = playerBaseY - rightJump * minDim() * 0.12f;

        drawSilhouettePlayer(canvas, leftX, leftY, true, leftSwing, leftJump > 0.1f, 0xFF7C80FD, 0xFFCFD2FF);
        drawSilhouettePlayer(canvas, rightX, rightY, false, rightSwing, rightJump > 0.1f, 0xFFF65151, 0xFFFFC1C6);

        float ctrlX = (startX + endX) * 0.5f;
        float ctrlY = isSmash ? (startY + endY) * 0.42f : peakY;
        float sx = quadBezier(startX, ctrlX, endX, phase);
        float sy = quadBezier(startY, ctrlY, endY, phase);

        int trailSteps = isSmash ? 14 : 10;
        for (int i = 1; i <= trailSteps; i++) {
            float tp = Math.max(0f, phase - i * (isSmash ? 0.035f : 0.022f));
            float tx = quadBezier(startX, ctrlX, endX, tp);
            float ty = quadBezier(startY, ctrlY, endY, tp);
            float frac = 1f - (i / (float) trailSteps);
            int trailColor = isSmash ? 0xFFFFD166 : 0xFF9EA2FF;
            int alpha = (int) ((isSmash ? 200 : 130) * frac * frac);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor((trailColor & 0x00FFFFFF) | (alpha << 24));
            canvas.drawCircle(tx, ty, minDim() * (isSmash ? 0.012f : 0.009f) * frac, paint);
        }

        float nextP = Math.min(1f, phase + 0.02f);
        float dx = quadBezier(startX, ctrlX, endX, nextP) - sx;
        float dy = quadBezier(startY, ctrlY, endY, nextP) - sy;
        float angleDeg = (float) Math.toDegrees(Math.atan2(dy, dx)) - 90f;

        drawHeroShuttle(canvas, sx, sy, angleDeg, isSmash);

        if (isSmash && phase < 0.35f) {
            drawSparkBurst(canvas, startX, startY, phase / 0.35f, 0xFFFFD166, minDim() * 0.09f);
        }
        if (isSmash && phase > 0.72f) {
            drawSparkBurst(canvas, endX, endY, (phase - 0.72f) / 0.28f, 0xFFF65151, minDim() * 0.08f);
        }
    }

    private float quadBezier(float p0, float p1, float p2, float t) {
        float inv = 1f - t;
        return inv * inv * p0 + 2f * inv * t * p1 + t * t * p2;
    }

    private void drawSilhouettePlayer(Canvas canvas, float feetX, float feetY, boolean facesRight,
                                      float swing, boolean jumping, int jerseyColor, int highlightColor) {
        float h = minDim() * 0.165f;
        float dir = facesRight ? 1f : -1f;

        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0x55000000);
        float shadowY = jumping ? feetY + h * 0.55f : feetY;
        float shadowScale = jumping ? 0.65f : 1f;
        canvas.drawOval(feetX - h * 0.28f * shadowScale, shadowY - 6f,
                feetX + h * 0.28f * shadowScale, shadowY + 6f, paint);

        float hipY = feetY - h * 0.42f;
        float shoulderY = feetY - h * 0.74f;
        float headY = feetY - h * 0.89f;

        linePaint.setColor(0xEE181626);
        linePaint.setStrokeCap(Paint.Cap.ROUND);
        linePaint.setStrokeWidth(h * 0.095f);
        float stride = jumping ? 0.16f : 0.22f;
        canvas.drawLine(feetX - dir * h * 0.05f, hipY, feetX - dir * h * stride, feetY, linePaint);
        canvas.drawLine(feetX + dir * h * 0.05f, hipY, feetX + dir * h * stride, feetY - (jumping ? h * 0.12f : 0f), linePaint);

        Path body = new Path();
        body.moveTo(feetX - h * 0.13f, shoulderY);
        body.lineTo(feetX + h * 0.13f, shoulderY);
        body.lineTo(feetX + h * 0.09f, hipY);
        body.lineTo(feetX - h * 0.09f, hipY);
        body.close();
        paint.setColor(jerseyColor);
        canvas.drawPath(body, paint);

        paint.setColor(0xFFECE9FB);
        canvas.drawCircle(feetX + dir * h * 0.02f, headY, h * 0.095f, paint);

        float armAngle = (-0.9f + swing * 1.45f) * dir;
        float handX = feetX + dir * h * 0.11f + sin(armAngle) * h * 0.34f;
        float handY = shoulderY + cos(armAngle) * h * (jumping ? -0.30f : -0.22f);
        linePaint.setColor(highlightColor);
        linePaint.setStrokeWidth(h * 0.055f);
        canvas.drawLine(feetX + dir * h * 0.09f, shoulderY + h * 0.03f, handX, handY, linePaint);

        float racketTipX = handX + sin(armAngle) * h * 0.32f;
        float racketTipY = handY - Math.abs(cos(armAngle)) * h * 0.28f;
        linePaint.setColor(0xFFFFFFFF);
        linePaint.setStrokeWidth(Math.max(2f, h * 0.022f));
        canvas.drawLine(handX, handY, racketTipX, racketTipY, linePaint);
        linePaint.setColor(highlightColor);
        linePaint.setStrokeWidth(Math.max(2.5f, h * 0.025f));
        canvas.drawCircle(racketTipX, racketTipY, h * 0.09f, linePaint);
        linePaint.setStrokeCap(Paint.Cap.BUTT);
    }

    private void drawHeroShuttle(Canvas canvas, float cx, float cy, float angleDeg, boolean isSmash) {
        float sz = minDim() * (isSmash ? 0.028f : 0.024f);
        drawGlowOrb(canvas, cx, cy, sz * (isSmash ? 2.6f : 2.0f), isSmash ? 0x99FFD166 : 0x667C80FD);
        canvas.save();
        canvas.translate(cx, cy);
        canvas.rotate(angleDeg);

        shuttlePath.reset();
        shuttlePath.moveTo(-sz * 0.72f, -sz * 0.95f);
        shuttlePath.lineTo(sz * 0.72f, -sz * 0.95f);
        shuttlePath.lineTo(sz * 0.28f, sz * 0.35f);
        shuttlePath.lineTo(-sz * 0.28f, sz * 0.35f);
        shuttlePath.close();

        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0xF2FFFFFF);
        canvas.drawPath(shuttlePath, paint);

        paint.setColor(isSmash ? 0xFFFFD166 : 0xFF7C80FD);
        canvas.drawCircle(0f, sz * 0.42f, sz * 0.30f, paint);
        canvas.restore();
    }

    private void drawSparkBurst(Canvas canvas, float cx, float cy, float progress, int color, float maxR) {
        float alpha = 1f - progress;
        linePaint.setStrokeWidth(Math.max(2f, 4f * alpha));
        linePaint.setColor((color & 0x00FFFFFF) | (((int) (220 * alpha)) << 24));
        canvas.drawCircle(cx, cy, maxR * progress, linePaint);
        for (int i = 0; i < 6; i++) {
            double ang = Math.toRadians(i * 60 + progress * 35);
            float r1 = maxR * (0.4f + 0.4f * progress);
            float r2 = maxR * (0.65f + 0.55f * progress);
            canvas.drawLine(
                    cx + (float) Math.cos(ang) * r1,
                    cy + (float) Math.sin(ang) * r1,
                    cx + (float) Math.cos(ang) * r2,
                    cy + (float) Math.sin(ang) * r2,
                    linePaint
            );
        }
    }
}
