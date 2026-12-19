package com.D7.XIT;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;

public class MainActivity extends Activity {

    TextView tvStatus, tvCountdown, tvDev, tvUpdates;
    Button btnStart;

    boolean useOnStart = false;
    boolean running = false;

    // مسار الحزمة الهدف (مملوك لك)
    static final String TARGET_PKG = "com.D7.shotter";
    static final String TARGET_PATH = "/sdcard/Android/data/" + TARGET_PKG + "/files/";

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_main);

        tvStatus = findViewById(R.id.tvStatus);
        tvCountdown = findViewById(R.id.tvCountdown);
        tvDev = findViewById(R.id.tvDev);
        tvUpdates = findViewById(R.id.tvUpdates);
        btnStart = findViewById(R.id.btnStart);

        tvDev.setOnClickListener(v -> openUrl("https://t.me/abod_7ro"));
        tvUpdates.setOnClickListener(v -> openUrl("https://t.me/D7Comunity"));
        btnStart.setOnClickListener(v -> handleStart());

        prepareAssets();
    }

    void prepareAssets() {
        try {
            copyAsset("start", new File(getFilesDir(), "start"));
            copyAsset("onstart", new File(getFilesDir(), "onstart"));
        } catch (Exception ignored) {}
    }

    void copyAsset(String name, File dst) throws Exception {
        InputStream in = getAssets().open(name);
        OutputStream out = new FileOutputStream(dst);
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) != -1) out.write(buf, 0, n);
        out.close();
        in.close();
    }

    void handleStart() {
        if (running) return;
        running = true;
        btnStart.setEnabled(false);
        tvCountdown.setVisibility(View.VISIBLE);
        tvStatus.setText("جاري الحقن...");

        new CountDownTimer(30000, 1000) {
            @Override public void onTick(long ms) { tvCountdown.setText(String.valueOf(ms / 1000)); }
            @Override public void onFinish() {
                tvCountdown.setText("0");
                doInject();
            }
        }.start();
    }

    void doInject() {
        String fileName = useOnStart ? "onstart" : "start";
        File src = new File(getFilesDir(), fileName);
        File dst = new File(TARGET_PATH, fileName);

        try {
            File dir = new File(TARGET_PATH);
            if (!dir.exists()) dir.mkdirs();
            InputStream in = new java.io.FileInputStream(src);
            OutputStream out = new FileOutputStream(dst);
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) != -1) out.write(buf, 0, n);
            out.close();
            in.close();

            Toast.makeText(this, "تم الحقن: " + fileName, Toast.LENGTH_LONG).show();
            tvStatus.setText("✅ تم الحقن (" + fileName + ")");
            useOnStart = !useOnStart;
            btnStart.setText(useOnStart ? "ON START" : "START");
        } catch (Exception e) {
            tvStatus.setText("❌ فشل: " + e.getMessage());
        }

        btnStart.setEnabled(true);
        running = false;
        tvCountdown.setVisibility(View.GONE);
    }

    void openUrl(String url) {
        try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url))); } catch (Exception ignored) {}
    }
}
