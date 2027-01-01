package com.xiaofanpu.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;

/** Only the colored marks are drawn here. Labels and tap targets are native views. */
final class StatsGraphics {
    static final int[] COLORS = {0xfff67e5c, 0xff14ad83, 0xff649ce9, 0xff94a6a0};
    private static final int GRID = 0xffd4e9e2;

    private StatsGraphics() {}

    static View ring(Context context, CookingStats.Mix mix) {
        return new View(context) {
            private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

            @Override protected void onDraw(Canvas canvas) {
                float radius = Math.min(getWidth(), getHeight()) / 2f;
                float stroke = radius * .22f;
                float r = radius - stroke / 2;
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(stroke);
                canvas.translate(getWidth() / 2f, getHeight() / 2f);
                if (mix.totalCount == 0) {
                    paint.setColor(GRID);
                    canvas.drawCircle(0, 0, r, paint);
                    return;
                }
                float start = -90f;
                for (int i = 0; i < mix.counts.length; i++) {
                    float angle = 360f * mix.counts[i] / mix.totalCount;
                    if (angle <= 0) continue;
                    float gap = angle == 360f ? 0 : Math.min(3.5f, angle * .15f);
                    paint.setColor(COLORS[i]);
                    canvas.drawArc(-r, -r, r, r, start + gap / 2f, angle - gap, false, paint);
                    start += angle;
                }
            }
        };
    }

    static View column(Context context, CookingStats.Mix mix, int max, int barHeight) {
        return new View(context) {
            private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

            @Override protected void onDraw(Canvas canvas) {
                float dp = getResources().getDisplayMetrics().density;
                float mid = getWidth() / 2f;
                float half = Math.min(mid * .64f, dp * 16);
                float bottom = getHeight() - dp;
                paint.setColor(GRID);
                paint.setStrokeWidth(dp * .6f);
                for (int line = 0; line <= 3; line++) {
                    float y = bottom - line * barHeight / 3f;
                    canvas.drawLine(0, y, getWidth(), y, paint);
                }
                if (mix.totalCount == 0) {
                    paint.setColor(0xffb5d2c7);
                    canvas.drawRoundRect(mid - half, bottom - dp * 2, mid + half, bottom, dp, dp, paint);
                    return;
                }
                float y = bottom;
                for (int i = mix.counts.length - 1; i >= 0; i--) {
                    if (mix.counts[i] == 0) continue;
                    float h = (float) barHeight * mix.counts[i] / max;
                    float gap = y == bottom ? 0 : Math.min(dp * 1.5f, h * .15f);
                    float radius = Math.min(dp * 4, h * .15f);
                    paint.setColor(COLORS[i]);
                    canvas.drawRoundRect(mid - half, y - h, mid + half, y - gap, radius, radius, paint);
                    y -= h;
                }
            }
        };
    }
}
