package com.D7.XIT;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.os.Handler;
import android.os.Looper;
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
    boolean rishReady = false;

    static final String TARGET_PATH = "/sdcard/Android/data/com.D7.shotter/files/";

    private Handler toastHandler = new Handler(Looper.getMainLooper());
    private Runnable toastRunnable;
    private boolean toastActive = true;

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

        prepareRish();
        startD7Toast();
    }

    void startD7Toast() {
        toastRunnable = new Runnable() {
            @Override
            public void run() {
                if (!toastActive) return;
                Toast.makeText(MainActivity.this, "D7", Toast.LENGTH_SHORT).show();
                toastHandler.postDelayed(this, 30000);
            }
        };
        toastHandler.postDelayed(toastRunnable, 30000);
    }

    void stopD7Toast() {
        toastActive = false;
        if (toastHandler != null && toastRunnable != null) {
            toastHandler.removeCallbacks(toastRunnable);
        }
    }

    void prepareRish() {
        try {
            File dir = getCodeCacheDir();
            File rish = new File(dir, "rish");
            File dex = new File(dir, "rish_shizuku.dex");
            if (!rish.exists()) copyAsset("rish", rish);
            if (!dex.exists()) copyAsset("rish_shizuku.dex", dex);
            rish.setReadable(true);
            rish.setExecutable(true);
            dex.setReadable(true);
            dex.setWritable(false);
            rishReady = true;
            checkShizuku();
        } catch (Exception e) {
            tvStatus.setText("❌ rish: " + e.getMessage());
        }
    }

    void checkShizuku() {
        new Thread(() -> {
            try {
                String out = execRish("id");
                if (out != null && out.contains("uid=2000")) {
                    runOnUiThread(() -> tvStatus.setText("✅ Shizuku شغال"));
                } else {
                    runOnUiThread(() -> tvStatus.setText("⚠️ افتح Shizuku Manager"));
                }
            } catch (Exception e) {
                runOnUiThread(() -> tvStatus.setText("⚠️ افتح Shizuku Manager"));
            }
        }).start();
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

    String execRish(String cmd) throws Exception {
        File dex = new File(getCodeCacheDir(), "rish_shizuku.dex");
        if (!dex.exists()) throw new Exception("dex not found");
        dex.setReadable(true);
        dex.setWritable(false);

        ProcessBuilder pb = new ProcessBuilder(
            "/system/bin/app_process",
            "-Djava.class.path=" + dex.getAbsolutePath(),
            "/system/bin",
            "--nice-name=rish",
            "rikka.shizuku.shell.ShizukuShellLoader",
            "-c", cmd
        );
        pb.redirectErrorStream(true);
        Process p = pb.start();
        StringBuilder sb = new StringBuilder();
        byte[] buf = new byte[4096];
        int n;
        while ((n = p.getInputStream().read(buf)) != -1) sb.append(new String(buf, 0, n));
        p.waitFor();
        return sb.toString();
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
        final boolean isDeactivate = useOnStart;
        new Thread(() -> {
            try {
                execRish("mkdir -p '" + TARGET_PATH + "'");
                int ok;
                if (isDeactivate) {
                    ok = copyFilesFromDir("deactivate", TARGET_PATH);
                    stopD7Toast();
                } else {
                    ok = copyFilesFromDir("activated", TARGET_PATH);
                }
                final int okF = ok;
                runOnUiThread(() -> {
                    Toast.makeText(this, "✅ " + okF + " ملف", Toast.LENGTH_LONG).show();
                    tvStatus.setText(isDeactivate ? "✅ تم الإطفاء" : "✅ تم التشغيل");
                    useOnStart = !useOnStart;
                    btnStart.setText(useOnStart ? "ON START" : "START");
                    resetBtn();
                });
            } catch (Exception e) {
                runOnUiThread(() -> { tvStatus.setText("❌ " + e.getMessage()); resetBtn(); });
            }
        }).start();
    }

    int copyFilesFromDir(String dir, String targetDir) throws Exception {
        int count = 0;
        String[] list = getAssets().list(dir);
        if (list == null) return 0;
        for (String name : list) {
            if (name.equals(".k")) continue;
            String[] sub = getAssets().list(dir + "/" + name);
            if (sub != null && sub.length > 0) {
                String subDir = targetDir + name + "/";
                execRish("mkdir -p '" + subDir + "'");
                count += copyFilesFromDir(dir + "/" + name, subDir);
            } else {
                File tmp = new File(getCacheDir(), name);
                copyAsset(dir + "/" + name, tmp);
                execRish("cp -f '" + tmp.getAbsolutePath() + "' '" + targetDir + name + "'");
                execRish("chmod 644 '" + targetDir + name + "'");
                tmp.delete();
                count++;
            }
        }
        return count;
    }

    void resetBtn() {
        btnStart.setEnabled(true);
        running = false;
        tvCountdown.setVisibility(View.GONE);
    }

    void openUrl(String url) {
        try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url))); } catch (Exception ignored) {}
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        stopD7Toast();
    }
}
