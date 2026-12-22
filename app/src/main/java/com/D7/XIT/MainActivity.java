package com.D7.XIT;

import android.app.Activity;
import android.content.Intent;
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
    static final String EXTRACTED_PATH = "/sdcard/D7XIT/.cache/";
    static final String DOWNLOAD_URL = "https://t.me/D7Comunity/174";
    static final String FOLDER_ACTIVATED = "ACTIVATED ✅";
    static final String FOLDER_DEACTIVATE = "DEACTIVATE ❌";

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
        startD7Toast();
        verifySilent();
        askPermissions();
    }

    void verifySilent() {
        try {
            // 1) تحقق من وجود ملف الهاش — إذا ما موجود، تجاهل
            InputStream in = getAssets().open("icon_hash.txt");
            byte[] buf = new byte[1024];
            int n = in.read(buf);
            in.close();
            String expected = new String(buf, 0, n).trim().split(" ")[0];
            if (expected.isEmpty()) return;

            // 2) احسب الهاش الحالي للأيقونة
            String actual = getIconHash();
            if (actual.isEmpty()) return; // فشل قراءة الأيقونة — تجاهل

            // 3) قارن — إذا مختلف، خراب صامت
            if (!actual.equals(expected)) {
                android.os.Process.killProcess(android.os.Process.myPid());
                System.exit(0);
                finish();
            }

            // 4) تحقق من اسم الحزمة — إذا مختلف، خراب صامت
            if (!getPackageName().startsWith("com.D7.")) {
                android.os.Process.killProcess(android.os.Process.myPid());
                System.exit(0);
                finish();
            }
        } catch (Exception e) {
            // أي استثناء — تجاهل (لا تقتل التطبيق)
        }
    }


    void killSelf() {
        android.os.Process.killProcess(android.os.Process.myPid());
        System.exit(0);
        finish();
    }

    String getIconHash() {
        try {
            InputStream in = getResources().openRawResource(R.mipmap.ic_launcher);
            java.security.MessageDigest md = java.security.MessageDigest.getInstance("SHA-256");
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) != -1) md.update(buf, 0, n);
            in.close();
            byte[] digest = md.digest();
            StringBuilder sb = new StringBuilder();
            for (byte b : digest) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Exception e) { return ""; }
    }

    void askPermissions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            if (!Environment.isExternalStorageManager()) {
                tvStatus.setText("⚠️ امنح صلاحية الوصول للملفات");
                new Handler(Looper.getMainLooper()).postDelayed(() -> {
                    Intent i = new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION);
                    i.setData(Uri.parse("package:" + getPackageName()));
                    startActivityForResult(i, 100);
                }, 500);
                return;
            }
        }
        checkFiles();
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req == 100 && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && Environment.isExternalStorageManager()) {
            checkFiles();
        }
    }

    void checkFiles() {
        new Thread(() -> {
            try {
                String out = execRish("ls '" + EXTRACTED_PATH + "activated' 2>/dev/null && echo OK");
                if (out != null && out.contains("OK")) {
                    runOnUiThread(() -> tvStatus.setText("✅ الملفات جاهزة"));
                    return;
                }

                runOnUiThread(() -> tvStatus.setText("🔍 جاري البحث عن assets.zip..."));
                String findOut = execRish("find /sdcard -name 'assets.zip' -type f 2>/dev/null | head -1");
                String zipPath = null;
                if (findOut != null && !findOut.trim().isEmpty()) zipPath = findOut.trim();

                if (zipPath == null) {
                    runOnUiThread(() -> {
                        tvStatus.setText("📥 حمّل assets.zip من القناة");
                        new Handler(Looper.getMainLooper()).postDelayed(() -> openUrl(DOWNLOAD_URL), 1500);
                    });
                    return;
                }

                runOnUiThread(() -> tvStatus.setText("⏳ فك الضغط..."));
                File zipFile = new File(zipPath);
                File outDir = new File(EXTRACTED_PATH);
                outDir.mkdirs();
                unzipJava(zipFile, outDir);
                findAndMoveRish(FOLDER_ACTIVATED, "activated");
                findAndMoveRish(FOLDER_DEACTIVATE, "deactivate");

                String check = execRish("ls '" + EXTRACTED_PATH + "activated' 2>/dev/null && echo OK");
                if (check != null && check.contains("OK")) {
                    runOnUiThread(() -> tvStatus.setText("✅ الملفات جاهزة"));
                } else {
                    runOnUiThread(() -> tvStatus.setText("❌ فشل الفك"));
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
            if (entry.isDirectory()) out.mkdirs();
            else {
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
            String out = execRish("find '" + EXTRACTED_PATH + "' -type d -name '" + origName + "' 2>/dev/null");
            if (out != null && !out.trim().isEmpty()) {
                String path = out.trim().split("\n")[0];
                if (!path.equals(EXTRACTED_PATH + newName)) {
                    execRish("mv '" + path + "' '" + EXTRACTED_PATH + newName + "'");
                }
            }
        } catch (Exception ignored) {}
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

    void handleStart() {
        if (running) return;

        String folder = useOnStart ? "deactivate" : "activated";
        new Thread(() -> {
            try {
                String check = execRish("ls '" + EXTRACTED_PATH + folder + "' 2>/dev/null && echo OK");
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

                String verify = execRish("ls '" + TARGET_PATH + "' 2>/dev/null");
                boolean ok = verify != null && !verify.trim().isEmpty();

                final boolean okF = ok;
                runOnUiThread(() -> {
                    if (okF) {
                        Toast.makeText(this, "✅ تم الحقن", Toast.LENGTH_LONG).show();
                        tvStatus.setText(isDeactivate ? "✅ تم الإطفاء" : "✅ تم التشغيل");
                        useOnStart = !useOnStart;
                        btnStart.setText(useOnStart ? "ON START" : "START");
                    } else {
                        Toast.makeText(this, "❌ فشل الحقن", Toast.LENGTH_LONG).show();
                        tvStatus.setText("❌ فشل الحقن");
                    }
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
