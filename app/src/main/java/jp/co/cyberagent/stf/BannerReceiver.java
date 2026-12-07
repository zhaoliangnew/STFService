package jp.co.cyberagent.stf;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

/**
 * 乐牛：平台通过 adb 发显式广播控制占用提示条。
 * 显示：am broadcast -n jp.co.cyberagent.stf/.BannerReceiver -a jp.co.cyberagent.stf.ACTION_BANNER_SHOW --es title "赵亮 · AI 自动化测试中" --es info "SN xxx · KEY xxx · IP 192.168.10.114" --el elapsed 720
 * 隐藏：am broadcast -n jp.co.cyberagent.stf/.BannerReceiver -a jp.co.cyberagent.stf.ACTION_BANNER_HIDE
 */
public class BannerReceiver extends BroadcastReceiver {
    public static final String ACTION_SHOW = "jp.co.cyberagent.stf.ACTION_BANNER_SHOW";
    public static final String ACTION_HIDE = "jp.co.cyberagent.stf.ACTION_BANNER_HIDE";
    private static final String TAG = "BannerReceiver";

    @Override
    public void onReceive(Context context, Intent intent) {
        String action = intent.getAction();
        if (ACTION_SHOW.equals(action)) {
            String title = intent.getStringExtra("title");
            String info = intent.getStringExtra("info");
            long elapsed = intent.getLongExtra("elapsed", 0L);
            Log.i(TAG, "show banner: " + title + ", elapsed " + elapsed + "s");
            OwnerBanner.show(context, title == null ? "设备使用中" : title, info, elapsed);
        } else if (ACTION_HIDE.equals(action)) {
            Log.i(TAG, "hide banner");
            OwnerBanner.hide(context);
        }
    }
}
