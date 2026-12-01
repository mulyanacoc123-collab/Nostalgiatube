package com.nostalgiatube;

import android.app.Application;
import java.io.PrintWriter;
import java.io.StringWriter;

/** Menyimpan laporan error terakhir supaya bisa ditampilkan saat aplikasi dibuka lagi (untuk difoto/dibagikan). */
public class App extends Application {
    @Override public void onCreate() {
        super.onCreate();
        final Thread.UncaughtExceptionHandler old = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler(new Thread.UncaughtExceptionHandler() {
            @Override public void uncaughtException(Thread t, Throwable e) {
                try {
                    StringWriter sw = new StringWriter();
                    e.printStackTrace(new PrintWriter(sw));
                    String info = "Android " + android.os.Build.VERSION.RELEASE + " (API " + android.os.Build.VERSION.SDK_INT
                            + "), " + android.os.Build.MANUFACTURER + " " + android.os.Build.MODEL + "\nThread: " + t.getName() + "\n";
                    getSharedPreferences("nt", MODE_PRIVATE).edit().putString("crash", info + sw).commit();
                } catch (Throwable ignored) {
                }
                if (old != null) old.uncaughtException(t, e);
            }
        });
    }
}
