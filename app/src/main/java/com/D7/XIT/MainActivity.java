package com.D7.XIT;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

public class MainActivity extends Activity {

    TextView tvStatus, tvCountdown, tvDev, tvUpdates;
    Button btnStart, btnShizuku;

    boolean useOnStart = false;
    boolean running = false;
    boolean rishReady = false;

    static final String TARGET_PATH = "/sdcard/Android/data/com.D7.shotter/files/";
    static final String EXTRACTED_PATH = "/sdcard/D7XIT/";
    static final String ZIP_PATH = "/sdcard/Download/assets.zip";
    static final String TELEGRAM_URL = "https://t.me/D7Comunity";

    private static final int REQ_PERM = 100;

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
        tvUpdates.setOnClickListener(v -> openUrl(TELEGRAM_URL));
        btnStart.setOnClickListener(v -> handleStart());
        btnShizuku.setOnClickListener(v -> checkShizuku());

        prepareRish();
        requestStoragePermission();
        startD7Toast();
    }

    // ═══════════ صلاحية الوصول للملفات ═══════════

    void requestStoragePermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            // أندرويد 11+ — يحتاج MANAGE_EXTERNAL_STORAGE
            if (!Environment.isExternalStorageManager()) {
                tvStatus.setText("⚠️ امنح صلاحية الوصول للملفات");
                new Handler(Looper.getMainLooper()).postDelayed(() -> {
                    Intent i = new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION);
                    i.setData(Uri.parse("package:" + getPackageName()));
                    startActivityForResult(i, REQ_PERM);
                }, 500);
                return;
            }
        } else {
            if (checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{
                    Manifest.permission.READ_EXTERNAL_STORAGE,
                    Manifest.permission.WRITE_EXTERNAL_STORAGE
                }, REQ_PERM);
                return;
            }
        }
        checkFiles();
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req == REQ_PERM) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                if (Environment.isExternalStorageManager()) {
                    checkFiles();
                } else {
                    tvStatus.setText("❌ الصلاحية مرفوضة");
                }
            }
        }
    }

    @Override
    public void onRequestPermissionsResult(int req, String[] perms, int[] grants) {
        super.onRequestPermissionsResult(req, perms, grants);
        if (req == REQ_PERM) {
            checkFiles();
        }
    }

    // ═══════════ فحص الملفات ═══════════

    void checkFiles() {
        new Thread(() -> {
            try {
                // 1) إذا activated موجودة مسبقاً
                String out = execRish("ls " + EXTRACTED_PATH + "activated 2>/dev/null && echo OK");
                if (out != null && out.contains("OK")) {
                    runOnUiThread(() -> tvStatus.setText("✅ الملفات جاهزة"));
                    return;
                }

                // 2) ابحث عن assets.zip في Download
                File zip = new File(ZIP_PATH);
                if (!zip.exists()) {
                    // ابحث في أماكن أخرى
                    String findOut = execRish("find /sdcard -name 'assets.zip' -type f 2>/dev/null | head -1");
                    if (findOut != null && !findOut.trim().isEmpty()) {
                        zip = new File(findOut.trim());
                    }
                }

                if (zip.exists()) {
                    runOnUiThread(() -> tvStatus.setText("⏳ فك الضغط..."));
                    unzipJava(zip, new File(EXTRACTED_PATH));
                    findAndMoveRish("ACTIVATED ✅", "activated");
                    findAndMoveRish("DEACTIVATE ❌", "deactivate");
                    runOnUiThread(() -> tvStatus.setText("✅ الملفات جاهزة"));
                } else {
                    // ما لقينا الـ ZIP — افتح تليجرام
                    runOnUiThread(() -> {
                        tvStatus.setText("📥 حمّل assets.zip من القناة");
                        new Handler(Looper.getMainLooper()).postDelayed(() -> {
                            openUrl(TELEGRAM_URL);
                        }, 1500);
                    });
                }
            } catch (Exception e) {
                runOnUiThread(() -> tvStatus.setText("❌ " + e.getMessage()));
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
