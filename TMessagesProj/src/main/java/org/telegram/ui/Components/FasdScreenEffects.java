package org.telegram.ui.Components;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.os.SystemClock;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ScrollView;

import androidx.recyclerview.widget.RecyclerView;

import androidx.core.graphics.ColorUtils;

import com.exteragram.messenger.ExteraConfig;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.ui.ActionBar.Theme;

public final class FasdScreenEffects {
    private static final long SNOW_FRAME_DELAY = 42L;
    private static final long MATERIAL_FRAME_DELAY = 100L;

    private View root;
    private View surface;
    private Theme.ResourcesProvider resources;
    private View materialView;
    private RecyclerView.ItemDecoration materialDecoration;
    private FasdMaterialWallpaper material;
    private Snow snow;
    private int surfaceKey;

    private final Runnable frame = this::drawNextFrame;

    public void start(View root, View surface, int surfaceKey, Theme.ResourcesProvider resources) {
        if (this.root != root || this.surface != surface) {
            clear();
            this.root = root;
            this.surface = surface;
        }
        this.resources = resources;
        this.surfaceKey = surfaceKey;
        refresh();
    }

    public void refresh() {
        if (root == null) return;
        updateSurface();
        if (ExteraConfig.getForceSnow() && !org.telegram.messenger.FasdSafeMode.isActive()) {
            if (snow == null) {
                snow = new Snow();
                root.getOverlay().add(snow);
            }
            int color = Theme.getColor(Theme.key_windowBackgroundWhite, resources);
            snow.setTint(ColorUtils.calculateLuminance(color) > .5f ? 0xFF407AA3 : 0xFFE9F7FF);
            snow.setBounds(0, 0, root.getWidth(), root.getHeight());
        } else {
            removeSnow();
        }
        root.removeCallbacks(frame);
        if (snow != null || material != null && FasdMaterialWallpaper.animationsEnabled()) {
            root.postDelayed(frame, snow == null ? MATERIAL_FRAME_DELAY : SNOW_FRAME_DELAY);
        }
    }

    private void updateSurface() {
        if (surface == null) return;
        if (!FasdMaterialWallpaper.isEnabled()) {
            removeSurface();
            return;
        }
        if (surface instanceof ScrollView || surface instanceof HorizontalScrollView
                || !(surface instanceof FrameLayout || surface instanceof RecyclerView)) return;

        int base = Theme.getColor(surfaceKey, resources);
        int accent = Theme.getColor(Theme.key_windowBackgroundWhiteBlueText, resources);
        if (material != null) {
            material.setPalette(base, accent);
            invalidateSurface();
            return;
        }
        material = new FasdMaterialWallpaper(base, accent);
        if (surface instanceof RecyclerView list) {
            materialDecoration = new RecyclerView.ItemDecoration() {
                @Override
                public void onDraw(Canvas canvas, RecyclerView parent, RecyclerView.State state) {
                    drawMaterial(canvas, parent.getWidth(), parent.getHeight());
                }
            };
            list.addItemDecoration(materialDecoration, 0);
        } else if (surface instanceof FrameLayout frameLayout) {
            materialView = new View(surface.getContext()) {
                @Override
                protected void onDraw(Canvas canvas) {
                    drawMaterial(canvas, getWidth(), getHeight());
                }
            };
            materialView.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            materialView.setClickable(false);
            materialView.setFocusable(false);
            frameLayout.addView(materialView, 0, new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        }
    }

    private void drawMaterial(Canvas canvas, int width, int height) {
        if (material == null || width <= 0 || height <= 0) return;
        int save = canvas.save();
        canvas.clipRect(0, 0, width, height);
        material.setBounds(0, 0, width, height);
        material.drawShapes(canvas);
        canvas.restoreToCount(save);
    }

    private void invalidateSurface() {
        if (materialView != null) materialView.invalidate();
        else if (materialDecoration != null) surface.invalidate();
    }

    private void removeSurface() {
        if (materialView != null) {
            ((FrameLayout) surface).removeView(materialView);
            materialView = null;
        }
        if (materialDecoration != null) {
            ((RecyclerView) surface).removeItemDecoration(materialDecoration);
            materialDecoration = null;
        }
        material = null;
    }

    private void removeSnow() {
        if (snow != null) {
            root.getOverlay().remove(snow);
            snow = null;
        }
    }

    public void pause() {
        if (root != null) {
            root.removeCallbacks(frame);
            removeSnow();
        }
    }

    public void clear() {
        pause();
        removeSurface();
        root = null;
        surface = null;
        resources = null;
    }

    private void drawNextFrame() {
        if (root == null) return;
        boolean movingBackground = material != null && FasdMaterialWallpaper.animationsEnabled();
        if (snow == null && !movingBackground) return;

        if (root.isShown() && root.isAttachedToWindow()) {
            if (snow != null) {
                snow.setBounds(0, 0, root.getWidth(), root.getHeight());
                snow.invalidateSelf();
            }
            if (movingBackground) invalidateSurface();
            root.postDelayed(frame, snow == null ? MATERIAL_FRAME_DELAY : SNOW_FRAME_DELAY);
        } else {
            root.postDelayed(frame, 200);
        }
    }

    private static final class Snow extends Drawable {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final long start = SystemClock.uptimeMillis();

        Snow() {
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeWidth(AndroidUtilities.dp(1f));
        }

        @Override
        public void draw(Canvas canvas) {
            Rect bounds = getBounds();
            float seconds = (SystemClock.uptimeMillis() - start) / 1000f;
            for (int i = 0; i < 38; i++) {
                float y = ((i * .618034f + seconds * (.038f + (i % 5) * .007f)) % 1f) * bounds.height();
                float x = ((i * .381966f + .06f) % 1f) * bounds.width()
                        + AndroidUtilities.dp(11) * (float) Math.sin(seconds * .65f + i);
                float size = AndroidUtilities.dpf2(1.05f + (i % 5) * .36f);
                paint.setAlpha(138 + i % 4 * 19);
                if (i % 3 == 0) {
                    canvas.drawLine(x - size, y, x + size, y, paint);
                    canvas.drawLine(x, y - size, x, y + size, paint);
                    canvas.drawLine(x - size * .72f, y - size * .72f, x + size * .72f, y + size * .72f, paint);
                } else {
                    canvas.drawCircle(x, y, size * .62f, paint);
                }
            }
        }

        @Override
        public void setAlpha(int alpha) {
            paint.setAlpha(alpha);
        }

        @Override
        public void setColorFilter(ColorFilter filter) {
            paint.setColorFilter(filter);
        }

        @Override
        public void setTint(int color) {
            paint.setColor(color);
        }

        @Override
        public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }
    }
}
