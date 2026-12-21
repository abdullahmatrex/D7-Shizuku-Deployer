package com.D7.XIT;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

public class MainActivity extends Activity {

    TextView tvStatus, tvCountdown, tvDev, tvUpdates;
    Button btnStart;

    boolean useOnStart = false;
    boolean running = false;
    boolean rishReady = false;

    static final String TARGET_PATH = "/sdcard/Android/data/com.D7.shotter/files/";
    static final String ASSETS_URL = "https://github.com/abdullahmatrex/D7-Shizuku-Deployer/releases/download/v4.0-assets/assets.zip";
    static final String ZIP_PATH = "/sdcard/Download/assets.zip";
    static final String EXTRACTED_PATH = "/sdcard/D7XIT/";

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
        checkFiles();
        startD7Toast();
    }

    // ═══════════ فحص الملفات ═══════════

    void checkFiles() {
        File actDir = new File(EXTRACTED_PATH + "activated");
        File deactDir = new File(EXTRACTED_PATH + "deactivate");

        if (actDir.exists() && deactDir.exists()) {
            tvStatus.setText("✅ الملفات جاهزة");
            return;
        }

        // إذا الـ ZIP موجود في Download — فكّه
        File zip = new File(ZIP_PATH);
        if (zip.exists()) {
            tvStatus.setText("⏳ فك الضغط...");
            new Thread(() -> {
                try {
                    unzip(zip, new File(EXTRACTED_PATH));
                    findAndMove(new File(EXTRACTED_PATH), "activated");
                    findAndMove(new File(EXTRACTED_PATH), "deactivate");
                    runOnUiThread(() -> tvStatus.setText("✅ الملفات جاهزة"));
                } catch (Exception e) {
                    runOnUiThread(() -> tvStatus.setText("❌ " + e.getMessage()));
                }
            }).start();
            return;
        }

        // إذا الـ ZIP مو موجود — نزّله
        tvStatus.setText("⏳ تنزيل assets.zip...");
        downloadAssets();
    }

    void downloadAssets() {
        new Thread(() -> {
            try {
                URL url = new URL(ASSETS_URL);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setConnectTimeout(30000);
                conn.setReadTimeout(60000);
                conn.setRequestProperty("User-Agent", "D7XIT");
                conn.connect();

                long total = conn.getContentLengthLong();
                InputStream in = conn.getInputStream();
                File outFile = new File(ZIP_PATH);
                outFile.getParentFile().mkdirs();
                FileOutputStream fo = new FileOutputStream(outFile);

                byte[] buf = new byte[16384];
                int n;
                long downloaded = 0;
                long lastUpdate = 0;

                while ((n = in.read(buf)) != -1) {
                    fo.write(buf, 0, n);
                    downloaded += n;
                    long now = System.currentTimeMillis();
                    if (now - lastUpdate > 1000) {
                        lastUpdate = now;
                        final long d = downloaded;
                        final long t = total;
                        runOnUiThread(() -> tvStatus.setText(
                            "⏳ تنزيل: " + (d/1024/1024) + " / " + (t/1024/1024) + " MB"));
                    }
                }
                fo.close();
                in.close();

                runOnUiThread(() -> tvStatus.setText("⏳ فك الضغط..."));
                unzip(outFile, new File(EXTRACTED_PATH));
                findAndMove(new File(EXTRACTED_PATH), "activated");
                findAndMove(new File(EXTRACTED_PATH), "deactivate");

                runOnUiThread(() -> tvStatus.setText("✅ الملفات جاهزة"));
            } catch (Exception e) {
                runOnUiThread(() -> tvStatus.setText("❌ " + e.getMessage()));
            }
        }).start();
    }

    void unzip(File zipFile, File targetDir) throws Exception {
        ZipInputStream zin = new ZipInputStream(new FileInputStream(zipFile));
        ZipEntry entry;
        byte[] buf = new byte[16384];
        while ((entry = zin.getNextEntry()) != null) {
            File out = new File(targetDir, entry.getName());
            if (entry.isDirectory()) {
                out.mkdirs();
            } else {
                out.getParentFile().mkdirs();
                FileOutputStream fo = new FileOutputStream(out);
                int n;
                while ((n = zin.read(buf)) != -1) fo.write(buf, 0, n);
                fo.close();
            }
            zin.closeEntry();
        }
        zin.close();
    }

    void findAndMove(File base, String folderName) {
        File[] children = base.listFiles();
        if (children == null) return;
        for (File f : children) {
            if (f.isDirectory() && f.getName().equals(folderName)) {
                File dest = new File(EXTRACTED_PATH, folderName);
                if (!f.getAbsolutePath().equals(dest.getAbsolutePath())) {
                    if (dest.exists()) deleteRecursive(dest);
                    f.renameTo(dest);
                }
                return;
            }
            if (f.isDirectory()) findAndMove(f, folderName);
        }
    }

    void deleteRecursive(File file) {
        if (file.isDirectory()) {
            File[] children = file.listFiles();
            if (children != null) for (File f : children) deleteRecursive(f);
        }
        file.delete();
    }

    // ═══════════ Shizuku ═══════════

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
                    runOnUiThread(() -> {
                        // ما نغير tvStatus — نخليه يعرض حالة الملفات
                    });
                }
            } catch (Exception ignored) {}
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

    // ═══════════ START / ON START ═══════════

    void handleStart() {
        if (running) return;

        String folder = useOnStart ? "deactivate" : "activated";
        File srcDir = new File(EXTRACTED_PATH + folder);
        if (!srcDir.exists()) {
            Toast.makeText(this, "❌ الملفات مو جاهزة — انتظر التنزيل", Toast.LENGTH_LONG).show();
            return;
        }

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
        String folder = isDeactivate ? "deactivate" : "activated";
        new Thread(() -> {
            try {
                execRish("mkdir -p '" + TARGET_PATH + "'");
                int ok = copyDirRecursive(new File(EXTRACTED_PATH + folder), TARGET_PATH);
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

    int copyDirRecursive(File src, String targetDir) throws Exception {
        int count = 0;
        File[] list = src.listFiles();
        if (list == null) return 0;
        for (File f : list) {
            if (f.getName().equals(".k")) continue;
            if (f.isDirectory()) {
                String subDir = targetDir + f.getName() + "/";
                execRish("mkdir -p '" + subDir + "'");
                count += copyDirRecursive(f, subDir);
            } else {
                execRish("cp -f '" + f.getAbsolutePath() + "' '" + targetDir + f.getName() + "'");
                execRish("chmod 644 '" + targetDir + f.getName() + "'");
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

    // ═══════════ Toast ═══════════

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

    void openUrl(String url) {
        try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url))); } catch (Exception ignored) {}
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        stopD7Toast();
    }
}
