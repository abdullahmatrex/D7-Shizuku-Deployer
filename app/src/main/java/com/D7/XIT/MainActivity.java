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
    Button btnStart, btnShizuku;

    boolean useOnStart = false;
    boolean running = false;
    boolean rishReady = false;
    boolean downloading = false;

    static final String TARGET_PATH = "/sdcard/Android/data/com.D7.shotter/files/";
    static final String EXTRACTED_PATH = "/sdcard/D7XIT/";
    static final String ZIP_PATH = "/sdcard/Download/assets.zip";
    static final String ASSETS_URL = "https://github.com/abdullahmatrex/D7-Shizuku-Deployer/releases/download/v4.0-assets/assets.zip";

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
        btnShizuku = findViewById(R.id.btnShizuku);

        tvDev.setOnClickListener(v -> openUrl("https://t.me/abod_7ro"));
        tvUpdates.setOnClickListener(v -> openUrl("https://t.me/D7Comunity"));
        btnStart.setOnClickListener(v -> handleStart());
        btnShizuku.setOnClickListener(v -> checkShizuku());

        prepareRish();
        checkFiles();
        startD7Toast();
    }

    void checkShizuku() {
        tvStatus.setText("⏳ فحص Shizuku...");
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

    // ═══════════ فحص الملفات ═══════════

    void checkFiles() {
        new Thread(() -> {
            try {
                String out = execRish("ls " + EXTRACTED_PATH + "activated 2>/dev/null && echo OK");
                if (out != null && out.contains("OK")) {
                    runOnUiThread(() -> tvStatus.setText("✅ الملفات جاهزة"));
                    return;
                }
                runOnUiThread(() -> tvStatus.setText("⏳ جاري تنزيل الملفات..."));
                downloadAndExtract();
            } catch (Exception e) {
                runOnUiThread(() -> tvStatus.setText("❌ " + e.getMessage()));
            }
        }).start();
    }

    // ═══════════ تحميل حقيقي ═══════════

    void downloadAndExtract() {
        if (downloading) return;
        downloading = true;

        new Thread(() -> {
            try {
                File outFile = new File(getCacheDir(), "assets.zip");
                if (!outFile.exists()) {
                    URL url = new URL(ASSETS_URL);
                    HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                    conn.setConnectTimeout(30000);
                    conn.setReadTimeout(120000);
                    conn.connect();

                    long total = conn.getContentLengthLong();
                    InputStream in = conn.getInputStream();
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
                }

                runOnUiThread(() -> tvStatus.setText("⏳ فك الضغط..."));

                // فك الـ zip عبر Java (مو rish)
                unzipJava(outFile, new File(EXTRACTED_PATH));

                // انقل الملفات عبر rish
                findAndMoveRish("ACTIVATED ✅", "activated");
                findAndMoveRish("DEACTIVATE ❌", "deactivate");

                runOnUiThread(() -> {
                    tvStatus.setText("✅ الملفات جاهزة");
                    downloading = false;
                });
            } catch (Exception e) {
                runOnUiThread(() -> {
                    tvStatus.setText("❌ " + e.getMessage());
                    downloading = false;
                });
            }
        }).start();
    }

    void unzipJava(File zipFile, File targetDir) throws Exception {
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

    void findAndMoveRish(String origName, String newName) {
        try {
            String out = execRish("find " + EXTRACTED_PATH + " -type d -name '" + origName + "' 2>/dev/null");
            if (out != null && !out.trim().isEmpty()) {
                String path = out.trim().split("\n")[0];
                if (!path.equals(EXTRACTED_PATH + newName)) {
                    execRish("mv '" + path + "' '" + EXTRACTED_PATH + newName + "'");
                }
            }
        } catch (Exception ignored) {}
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
        new Thread(() -> {
            try {
                String check = execRish("ls " + EXTRACTED_PATH + folder + " 2>/dev/null && echo OK");
                if (check == null || !check.contains("OK")) {
                    runOnUiThread(() -> Toast.makeText(this, "❌ الملفات مو جاهزة", Toast.LENGTH_LONG).show());
                    return;
                }
                runOnUiThread(() -> {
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
                });
            } catch (Exception e) {
                runOnUiThread(() -> tvStatus.setText("❌ " + e.getMessage()));
            }
        }).start();
    }

    void doInject() {
        final boolean isDeactivate = useOnStart;
        String folder = isDeactivate ? "deactivate" : "activated";
        new Thread(() -> {
            try {
                execRish("mkdir -p '" + TARGET_PATH + "'");
                execRish("cp -rf '" + EXTRACTED_PATH + folder + "/.' '" + TARGET_PATH + "'");
                runOnUiThread(() -> {
                    Toast.makeText(this, "✅ تم", Toast.LENGTH_LONG).show();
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
