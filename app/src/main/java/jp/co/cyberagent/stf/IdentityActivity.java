package jp.co.cyberagent.stf;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.KeyguardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.telephony.TelephonyManager;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;

public class IdentityActivity extends Activity {
    private static final String TAG = "IdentityActivity";

    public static final String ACTION_IDENTITY = "jp.co.cyberagent.stf.ACTION_IDENTIFY";

    public static final String EXTRA_SERIAL = "serial";

    private static final int AUTO_CLOSE_SECONDS = 10;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private Button closeButton;
    private int secondsLeft = AUTO_CLOSE_SECONDS;

    private final Runnable countdown = new Runnable() {
        @Override
        public void run() {
            if (secondsLeft <= 0) {
                finish();
                return;
            }
            closeButton.setText("关闭（" + secondsLeft + " 秒后自动关闭）");
            secondsLeft--;
            handler.postDelayed(this, 1000);
        }
    };

    @Override
    protected void onResume() {
        super.onResume();
        handler.removeCallbacks(countdown);
        handler.post(countdown);
    }

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(countdown);
        // 被别的页面盖住或切走就直接关掉，不留在后台再冒出来
        finish();
    }

    private interface SecuredGetter<T> {
        T get();
    }

    private String getSecuredId( SecuredGetter<String> supplier ) {
        try {
            return supplier.get();
        } catch(SecurityException e) {
            return "secured";
        }
    }

    @SuppressLint("MissingPermission")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        Intent intent = getIntent();

        LinearLayout layout = new LinearLayout(this);
        layout.setKeepScreenOn(true);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.MATCH_PARENT
        ));

        layout.setBackgroundColor(Color.RED);
        layout.setPadding(16, 16, 16, 16);
        layout.setGravity(Gravity.CENTER);


        String serial = intent.getStringExtra(EXTRA_SERIAL);

        if (serial == null) {
            serial = getProperty("ro.serialno", "unknown");
        }

        // 乐牛：只在网页上手动点“识别”时出现，用来在桌上找到这台设备；10 秒后自动关闭，点屏幕或按钮也能关
        TextView headline = new TextView(this);
        headline.setGravity(Gravity.CENTER);
        headline.setTextColor(Color.WHITE);
        headline.setTextSize(32f);
        headline.setText("就是这台设备");
        layout.addView(headline);

        layout.addView(createLabel("序列号"));
        layout.addView(createData(serial));
        layout.addView(createLabel("型号"));
        layout.addView(createData(getProperty("ro.product.model", "unknown")));
        layout.addView(createLabel("系统版本"));
        layout.addView(createData("Android " + Build.VERSION.RELEASE + "（SDK " + Build.VERSION.SDK_INT + "）"));

        closeButton = new Button(this);
        closeButton.setTextSize(20f);
        closeButton.setOnClickListener(v -> finish());
        LinearLayout.LayoutParams buttonParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        buttonParams.topMargin = 48;
        layout.addView(closeButton, buttonParams);
        layout.setOnClickListener(v -> finish());

        requestWindowFeature(Window.FEATURE_NO_TITLE);
        ensureVisibility();
        setContentView(layout);
    }

    private View createLabel(String text) {
        TextView titleView = new TextView(this);
        titleView.setGravity(Gravity.CENTER);
        titleView.setTextColor(Color.argb(200, 255, 255, 255));
        titleView.setTextSize(16f);
        titleView.setText(text);
        return titleView;
    }

    private View createData(String text) {
        TextView dataView = new TextView(this);
        dataView.setGravity(Gravity.CENTER);
        dataView.setTextColor(Color.WHITE);
        dataView.setTextSize(24f);
        dataView.setText(text);
        return dataView;
    }

    private void ensureVisibility() {
        Window window = getWindow();

        window.addFlags(WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON);
        window.addFlags(WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD);
        window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED);

        unlock();

        WindowManager.LayoutParams params = window.getAttributes();
        params.screenBrightness = 1.0f;
        window.setAttributes(params);
    }

    private String getProperty(String name, String defaultValue) {
        try {
            Class<?> SystemProperties = Class.forName("android.os.SystemProperties");
            Method get = SystemProperties.getMethod("get", String.class, String.class);
            return (String) get.invoke(SystemProperties, name, defaultValue);
        }
        catch (ClassNotFoundException e) {
            Log.e(TAG, "Class.forName() failed", e);
            return defaultValue;
        }
        catch (NoSuchMethodException e) {
            Log.e(TAG, "getMethod() failed", e);
            return defaultValue;
        }
        catch (InvocationTargetException e) {
            Log.e(TAG, "invoke() failed", e);
            return defaultValue;
        }
        catch (IllegalAccessException e) {
            Log.e(TAG, "invoke() failed", e);
            return defaultValue;
        }
    }

    @SuppressWarnings("deprecation")
    private void unlock() {
        KeyguardManager keyguardManager = (KeyguardManager) getSystemService(KEYGUARD_SERVICE);
        keyguardManager.newKeyguardLock("InputService/Unlock").disableKeyguard();
    }

    public static class IntentBuilder {
        @Nullable
        private String serial;

        public IntentBuilder() {
        }

        public IntentBuilder serial(@NonNull String serial) {
            this.serial = serial;
            return this;
        }

        public Intent build(Context context) {
            Intent intent = new Intent(context.getApplicationContext(), IdentityActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            if (serial != null) {
                intent.putExtra(IdentityActivity.EXTRA_SERIAL, serial);
            }
            return intent;
        }
    }
}
