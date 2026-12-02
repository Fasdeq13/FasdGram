package com.exteragram.messenger.badges;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.PixelFormat;
import android.graphics.drawable.Drawable;

import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.R;

final class FasdBadgeDrawable extends Drawable {
    private final Drawable logo = ApplicationLoader.applicationContext.getDrawable(R.drawable.fasd_developer_badge).mutate();

    @Override public void draw(Canvas canvas) {
        logo.setBounds(getBounds());
        logo.draw(canvas);
    }

    @Override public void setAlpha(int alpha) {
        logo.setAlpha(alpha);
    }

    @Override public void setColorFilter(ColorFilter filter) {}

    @Override public int getOpacity() {
        return PixelFormat.TRANSLUCENT;
    }
}
