package org.telegram.ui.Components;

import android.animation.ValueAnimator;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.drawable.ColorDrawable;
import android.os.Build;
import android.os.SystemClock;

import androidx.core.graphics.ColorUtils;

import com.exteragram.messenger.ExteraConfig;

import org.telegram.messenger.FasdSafeMode;

public final class FasdMaterialWallpaper extends ColorDrawable {
    private static final float[][] SHAPES = {
        { .17f, .14f, .22f, 9f },
        { .89f, .26f, .28f, -24f },
        { .29f, .49f, .13f, 28f },
        { .80f, .72f, .23f, -12f },
        { .08f, .92f, .27f, 19f }
    };
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path flower = new Path();
    private final Path diamond = new Path();
    private final int[] colors = new int[2];
    private int paletteSurface;
    private int paletteAccent;
    private boolean paletteSet;

    public FasdMaterialWallpaper(int surface, int accent) {
        super(surface);
        setPalette(surface, accent);
        for (int i = 0; i <= 144; i++) {
            double angle = i * Math.PI / 72;
            float radius = .86f + .14f * (float) Math.cos(angle * 10);
            float x = radius * (float) Math.cos(angle);
            float y = radius * (float) Math.sin(angle);
            if (i == 0) flower.moveTo(x, y); else flower.lineTo(x, y);
        }
        flower.close();
        diamond.moveTo(0, -1);
        diamond.cubicTo(.20f, -.34f, .34f, -.20f, 1, 0);
        diamond.cubicTo(.34f, .20f, .20f, .34f, 0, 1);
        diamond.cubicTo(-.20f, .34f, -.34f, .20f, -1, 0);
        diamond.cubicTo(-.34f, -.20f, -.20f, -.34f, 0, -1);
        diamond.close();
    }

    public void setPalette(int surface, int accent) {
        if (paletteSet && paletteSurface == surface && paletteAccent == accent) return;
        paletteSet = true;
        paletteSurface = surface;
        paletteAccent = accent;
        setColor(surface);
        colors[0] = ColorUtils.blendARGB(surface, accent, .18f);
        colors[1] = ColorUtils.blendARGB(surface, accent, .26f);
    }

    public static boolean animationsEnabled() {
        return isEnabled() && (Build.VERSION.SDK_INT < 26 || ValueAnimator.areAnimatorsEnabled());
    }

    public static boolean isEnabled() {
        return ExteraConfig.getFasdMaterialBackground() && !FasdSafeMode.isActive();
    }

    @Override
    public void draw(Canvas canvas) {
        super.draw(canvas);
        drawShapes(canvas);
    }

    public void drawShapes(Canvas canvas) {
        Rect bounds = getBounds();
        float width = bounds.width();
        float height = bounds.height();
        float phase = animationsEnabled() ? (SystemClock.uptimeMillis() % 20000L) / 20000f * 6.283185f : 0f;
        for (int i = 0; i < SHAPES.length; i++) {
            float[] shape = SHAPES[i];
            float offset = phase + i * 1.4f;
            float scale = width * shape[2];
            float x = bounds.left + width * (shape[0] + .045f * (float) Math.sin(offset));
            float y = bounds.top + height * (shape[1] + .032f * (float) Math.cos(offset));
            paint.setColor(colors[i % colors.length]);
            paint.setAlpha(getAlpha());
            int save = canvas.save();
            canvas.translate(x, y);
            canvas.rotate(shape[3] + 9f * (float) Math.sin(offset));
            canvas.scale(scale, scale);
            canvas.drawPath(i == 2 ? diamond : flower, paint);
            canvas.restoreToCount(save);
        }
    }
}
