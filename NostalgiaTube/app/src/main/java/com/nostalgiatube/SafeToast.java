package com.nostalgiatube;

import android.content.Context;
import android.os.Build;
import android.os.Handler;
import android.os.Message;
import android.widget.Toast;
import java.lang.reflect.Field;

/**
 * Toast yang tidak membuat aplikasi force close di Android 7.1 (BadTokenException: "Unable to add window -- token
 * ... is not valid"), yang terjadi saat thread utama sedang lambat. Pada API 25 handler internal Toast dibungkus
 * dengan try/catch; di versi lain berperilaku seperti Toast biasa.
 */
final class SafeToast {
    private SafeToast() {}

    static void show(Context c, String text) {
        try {
            Toast t = Toast.makeText(c.getApplicationContext(), text, Toast.LENGTH_SHORT);
            if (Build.VERSION.SDK_INT == 25) patch(t);
            t.show();
        } catch (Throwable ignored) {
        }
    }

    private static void patch(Toast t) {
        try {
            Field fTn = Toast.class.getDeclaredField("mTN");
            fTn.setAccessible(true);
            Object tn = fTn.get(t);
            Field fH = tn.getClass().getDeclaredField("mHandler");
            fH.setAccessible(true);
            final Handler orig = (Handler) fH.get(tn);
            fH.set(tn, new Handler(orig.getLooper()) {
                @Override public void handleMessage(Message msg) {
                    try {
                        orig.handleMessage(msg);
                    } catch (Throwable ignored) {
                    }
                }
            });
        } catch (Throwable ignored) {
        }
    }
}
