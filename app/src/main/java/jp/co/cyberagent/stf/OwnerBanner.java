package jp.co.cyberagent.stf;

import android.content.Context;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.provider.Settings;
import android.util.Log;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.WindowManager;
import android.widget.TextView;

/**
 * 乐牛：设备被占用时在屏幕右下角显示一行浅色水印，告诉现场的人“谁在用、用了多久”，不挡界面。
 * 提示条不接收触摸，点它等于点下面的界面，不影响自动化测试和现场操作。
 * 平台占用时发广播显示，释放时发广播隐藏；时长在设备上按开机时间自己走，不依赖设备时钟。
 */
public final class OwnerBanner {
    private static final String TAG = "OwnerBanner";
    private static final long TICK_MS = 30_000L;

    private static final Handler handler = new Handler(Looper.getMainLooper());
    private static TextView view;
    private static String title;
    private static String info;
    private static long startedAtElapsed;

    private static final Runnable tick = new Runnable() {
        @Override
        public void run() {
            render();
            handler.postDelayed(this, TICK_MS);
        }
    };

    private OwnerBanner() {
    }

    /** @param elapsedSeconds 平台算好的已占用秒数，设备从这个数接着往上走 */
    /** @param newInfo 跟在后面的 SN、KEY、IP，方便现场核对是哪台设备；可以为空 */
    public static void show(final Context context, final String newTitle, final String newInfo, final long elapsedSeconds) {
        handler.post(() -> {
            title = newTitle;
            info = newInfo;
            startedAtElapsed = SystemClock.elapsedRealtime() - Math.max(0, elapsedSeconds) * 1000L;
            if (view == null && !attach(context.getApplicationContext())) {
                return;
            }
            handler.removeCallbacks(tick);
            tick.run();
        });
    }

    public static void hide(final Context context) {
        handler.post(() -> {
            handler.removeCallbacks(tick);
            if (view != null) {
                try {
                    WindowManager wm = (WindowManager) context.getApplicationContext().getSystemService(Context.WINDOW_SERVICE);
                    wm.removeView(view);
                } catch (RuntimeException e) {
                    Log.w(TAG, "remove banner failed", e);
                }
                view = null;
            }
        });
    }

    private static boolean attach(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(context)) {
            Log.w(TAG, "no overlay permission, run: appops set jp.co.cyberagent.stf SYSTEM_ALERT_WINDOW allow");
            return false;
        }
        TextView banner = new TextView(context);
        // 右下角水印：白字 + 淡阴影 + 很淡的深色圆角底，深色浅色界面上都能看清，只占角落一小块
        banner.setTextColor(Color.argb(220, 255, 255, 255));
        banner.setShadowLayer(3f, 0f, 1f, Color.argb(160, 0, 0, 0));
        banner.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
        android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
        bg.setColor(Color.argb(90, 0, 0, 0));
        bg.setCornerRadius(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 6, context.getResources().getDisplayMetrics()));
        banner.setBackground(bg);
        banner.setGravity(Gravity.END);
        banner.setMaxLines(2);
        banner.setIncludeFontPadding(false);
        int pad = (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 4, context.getResources().getDisplayMetrics());
        banner.setPadding(pad * 2, pad, pad * 2, pad);

        int type = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                : WindowManager.LayoutParams.TYPE_PHONE;
        WindowManager.LayoutParams params = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                type,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT);
        params.gravity = Gravity.BOTTOM | Gravity.END;
        params.x = pad * 2;
        params.y = pad * 2;
        try {
            WindowManager wm = (WindowManager) context.getSystemService(Context.WINDOW_SERVICE);
            wm.addView(banner, params);
            view = banner;
            return true;
        } catch (RuntimeException e) {
            Log.w(TAG, "add banner failed", e);
            return false;
        }
    }

    private static void render() {
        if (view == null) {
            return;
        }
        long minutes = (SystemClock.elapsedRealtime() - startedAtElapsed) / 60_000L;
        String line = title + " · 已用 " + formatDuration(minutes);
        view.setText(info == null || info.isEmpty() ? line : line + "\n" + info);
    }

    static String formatDuration(long minutes) {
        if (minutes < 1) {
            return "不到 1 分钟";
        }
        if (minutes < 60) {
            return minutes + " 分钟";
        }
        long hours = minutes / 60;
        long rest = minutes % 60;
        return rest == 0 ? hours + " 小时" : hours + " 小时 " + rest + " 分钟";
    }
}
