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
        String folder = useOnStart ? "onactivity" : "activity";
        try {
            File dir = new File(TARGET_PATH);
            if (!dir.exists()) dir.mkdirs();

            String[] list = getAssets().list(folder);
            if (list == null || list.length == 0) {
                tvStatus.setText("❌ مجلد " + folder + " فارغ");
                finish();
                return;
            }

            int ok = 0;
            for (String name : list) {
                InputStream in = getAssets().open(folder + "/" + name);
                OutputStream out = new FileOutputStream(new File(dir, name));
                byte[] buf = new byte[8192];
                int n;
                while ((n = in.read(buf)) != -1) out.write(buf, 0, n);
                out.close();
                in.close();
                ok++;
            }

            Toast.makeText(this, "تم حقن " + ok + " ملف", Toast.LENGTH_LONG).show();
            tvStatus.setText("✅ تم الحقن (" + folder + ") → " + TARGET_PATH);
            useOnStart = !useOnStart;
            btnStart.setText(useOnStart ? "ON START" : "START");
        } catch (Exception e) {
            tvStatus.setText("❌ فشل: " + e.getMessage());
        }

        btnStart.setEnabled(true);
        running = false;
        tvCountdown.setVisibility(View.GONE);
    }

    void finish() {
        btnStart.setEnabled(true);
        running = false;
        tvCountdown.setVisibility(View.GONE);
    }

    void openUrl(String url) {
        try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url))); } catch (Exception ignored) {}
    }
}
