package com.D7.XIT;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.content.SharedPreferences;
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

public class MainActivity extends Activity {

    static final String TARGET_PATH = "/sdcard/Android/data/";

    TextView tvStatus, tvCountdown, tvDev, tvUpdates;
    Button btnStart, btnShizuku;

    boolean useOnStart = false;
    boolean running = false;

    static final String HIDDEN_DIR = "/sdcard/1dfi2j/";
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

        if (!Integrity.verifyPackage(this)) {
            Integrity.blockAndExit(this);
            return;
        }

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
        askPermissions();
        loadState();
    }

    void askPermissions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            if (!Environment.isExternalStorageManager()) {
                setStatus("🔐 امنح صلاحية الوصول للملفات");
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

    void loadState() {
        try {
            SharedPreferences sp = getSharedPreferences("d7_state", MODE_PRIVATE);
            useOnStart = sp.getBoolean("use_on_start", false);
            btnStart.setText(useOnStart ? "إيقاف" : "تشغيل");
        } catch (Exception ignored) {}
    }

    void saveState() {
        try {
            SharedPreferences sp = getSharedPreferences("d7_state", MODE_PRIVATE);
            sp.edit().putBoolean("use_on_start", useOnStart).apply();
        } catch (Exception ignored) {}
    }

    void setStatus(String text) {
        runOnUiThread(() -> tvStatus.setText(text));
    }

    void checkFiles() {
        new Thread(() -> {
            try {
                File actDir = new File(HIDDEN_DIR + "activated");
                File deactDir = new File(HIDDEN_DIR + "deactivate");

                if (actDir.exists() && deactDir.exists()) {
                    int a = countFilesJava(actDir);
                    int d = countFilesJava(deactDir);
                    if (a > 0 && d > 0) {
                        setStatus("✅ تم إنشاء المجلدات (" + a + "+" + d + " ملف)");
                        return;
                    }
                }

                setStatus("🔍 البحث عن ملف الأصول...");
                File zip = findAssetsZip();
                if (zip == null) {
                    setStatus("📥 حمّل ملف الأصول من القناة");
                    new Handler(Looper.getMainLooper()).postDelayed(() -> openUrl(DOWNLOAD_URL), 1500);
                    return;
                }

                File hiddenDir = new File(HIDDEN_DIR);
                hiddenDir.mkdirs();
                File hiddenZip = new File(HIDDEN_DIR + "assets.zip");
                if (!zip.getAbsolutePath().equals(hiddenZip.getAbsolutePath())) {
                    setStatus("📦 نقل ملف الأصول...");
                    execRish("mv '" + zip.getAbsolutePath() + "' '" + hiddenZip.getAbsolutePath() + "'");
                }

                setStatus("⏳ فك الضغط...");
                unzipJava(hiddenZip, hiddenDir);

                setStatus("📦 تنظيم المجلدات...");
                File foundAct = findDirRecursive(hiddenDir, FOLDER_ACTIVATED);
                if (foundAct == null) foundAct = findDirRecursive(hiddenDir, "ACTIVATED");
                if (foundAct == null) foundAct = findDirRecursive(hiddenDir, "activated");
                File foundDeact = findDirRecursive(hiddenDir, FOLDER_DEACTIVATE);
                if (foundDeact == null) foundDeact = findDirRecursive(hiddenDir, "DEACTIVATE");
                if (foundDeact == null) foundDeact = findDirRecursive(hiddenDir, "deactivate");

                if (foundAct == null || foundDeact == null) {
                    setStatus("❌ لم يتم العثور على الملفات");
                    return;
                }

                if (actDir.exists()) deleteRecursive(actDir);
                if (deactDir.exists()) deleteRecursive(deactDir);
                foundAct.renameTo(actDir);
                foundDeact.renameTo(deactDir);
                hiddenZip.delete();

                int a = countFilesJava(actDir);
                int d = countFilesJava(deactDir);
                if (a > 0 && d > 0) {
                    setStatus("✅ تم إنشاء المجلدات (" + a + "+" + d + " ملف)");
                } else {
                    setStatus("⚠️ المجلدات فارغة");
                }
            } catch (Exception e) {
                setStatus("❌ " + e.getMessage());
            }
        }).start();
    }

    File findAssetsZip() {
        String[] quickPaths = {
            HIDDEN_DIR + "assets.zip",
            "/sdcard/Download/assets.zip",
            "/sdcard/Download/Telegram/assets.zip",
            "/sdcard/Download/Telegram/هذا ملف الحقن.zip"
        };
        for (String p : quickPaths) {
            File f = new File(p);
            if (f.exists() && f.isFile()) return f;
        }
        return searchFile(new File("/sdcard"), "assets.zip", 5);
    }

    File searchFile(File dir, String name, int maxDepth) {
        if (maxDepth <= 0 || dir == null || !dir.exists()) return null;
        try {
            File[] files = dir.listFiles();
            if (files == null) return null;
            for (File f : files) {
                if (f.isFile() && f.getName().equalsIgnoreCase(name)) return f;
            }
            for (File f : files) {
                if (f.isDirectory() && !f.getName().startsWith(".")) {
                    File found = searchFile(f, name, maxDepth - 1);
                    if (found != null) return found;
                }
            }
        } catch (Exception ignored) {}
        return null;
    }

    File findDirRecursive(File dir, String name) {
        try {
            File[] files = dir.listFiles();
            if (files == null) return null;
            for (File f : files) {
                if (f.isDirectory() && f.getName().equals(name)) return f;
            }
            for (File f : files) {
                if (f.isDirectory()) {
                    File found = findDirRecursive(f, name);
                    if (found != null) return found;
                }
            }
        } catch (Exception ignored) {}
        return null;
    }

    void deleteRecursive(File file) {
        if (file.isDirectory()) {
            File[] children = file.listFiles();
            if (children != null) for (File f : children) deleteRecursive(f);
        }
        file.delete();
    }

    void unzipJava(File zipFile, File targetDir) throws Exception {
        java.util.zip.ZipInputStream zin = new java.util.zip.ZipInputStream(new FileInputStream(zipFile));
        java.util.zip.ZipEntry entry;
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

    int countFilesJava(File dir) {
        int c = 0;
        File[] ff = dir.listFiles();
        if (ff != null) for (File f : ff) c += f.isDirectory() ? countFilesJava(f) : 1;
        return c;
    }

    void checkShizuku() {
        setStatus("⏳ فحص Shizuku...");
        new Thread(() -> {
            try {
                String out = execRish("id");
                if (out != null && out.contains("uid=2000")) {
                    setStatus("✅ Shizuku يعمل");
                } else {
                    setStatus("⚠️ افتح مدير Shizuku");
                }
            } catch (Exception e) {
                setStatus("⚠️ افتح مدير Shizuku");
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
        } catch (Exception e) {
            setStatus("❌ خطأ rish: " + e.getMessage());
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
        if (!dex.exists()) throw new Exception("ملف dex غير موجود");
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
        File srcDir = new File(HIDDEN_DIR + folder);
        if (!srcDir.exists() || countFilesJava(srcDir) == 0) {
            setStatus("❌ الملفات غير جاهزة");
            return;
        }

        running = true;
        btnStart.setEnabled(false);
        btnStart.setAlpha(0.4f);
        tvCountdown.setVisibility(View.VISIBLE);
        setStatus("⏳ جاري التحضير...");

        new CountDownTimer(30000, 1000) {
            @Override public void onTick(long ms) {
                tvCountdown.setText(String.valueOf(ms / 1000));
                if (ms < 30000 && ms > 28000) setStatus("⏳ جاري التحضير...");
                else if (ms < 15000 && ms > 14000) setStatus("⏳ التحقق...");
                else if (ms < 5000 && ms > 4000) setStatus("⏳ جاري الحقن...");
            }
            @Override public void onFinish() {
                tvCountdown.setText("0");
                doInject();
            }
        }.start();
    }

        void doInject() {
        final boolean isDeactivate = useOnStart;
        String folder = isDeactivate ? "deactivate" : "activated";

        setStatus("⏳ جاري الحقن...");

        new Thread(() -> {
            try {
                execRish("mkdir -p '" + TARGET_PATH + "'");
                execRish("cd '" + HIDDEN_DIR + folder + "' && find . -type f ! -path '*/UnityShaderCache/*' -exec cp --parents {} '" + TARGET_PATH + "' \\;");
                execRish("find '" + TARGET_PATH + "' -type d -name 'UnityShaderCache' -exec rm -rf {} + 2>/dev/null");

                String srcCountStr = execRish("cd '" + HIDDEN_DIR + folder + "' && find . -type f ! -path '*/UnityShaderCache/*' | wc -l");
                String dstCountStr = execRish("find '" + TARGET_PATH + "' -type f 2>/dev/null | wc -l");
                int srcCount = 0, dstCount = 0;
                try { srcCount = Integer.parseInt(srcCountStr.trim()); } catch (Exception ignored) {}
                try { dstCount = Integer.parseInt(dstCountStr.trim()); } catch (Exception ignored) {}

                final int finalSrc = srcCount;
                final int finalDst = dstCount;

                runOnUiThread(() -> {
                    if (finalDst >= finalSrc && finalSrc > 0) {
                        Toast.makeText(this, "✅ تم الحقن بنجاح (" + finalDst + " ملف)", Toast.LENGTH_LONG).show();
                        setStatus(isDeactivate ? "✅ تم الإطفاء (" + finalDst + " ملف)" : "✅ تم التشغيل (" + finalDst + " ملف)");
                        useOnStart = !useOnStart;
                        btnStart.setText(useOnStart ? "إيقاف" : "تشغيل");
                        saveState();
                    } else if (finalDst > 0) {
                        Toast.makeText(this, "⚠️ حقن جزئي (" + finalDst + "/" + finalSrc + ")", Toast.LENGTH_LONG).show();
                        setStatus("⚠️ حقن جزئي (" + finalDst + "/" + finalSrc + ")");
                    } else {
                        Toast.makeText(this, "❌ فشل الحقن", Toast.LENGTH_LONG).show();
                        setStatus("❌ فشل الحقن");
                    }
                    resetBtn();
                });
            } catch (Exception e) {
                runOnUiThread(() -> { setStatus("❌ " + e.getMessage()); resetBtn(); });
            }
        }).start();
    }

    void resetBtn() {
        btnStart.setEnabled(true);
        btnStart.setAlpha(1f);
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
        if (toastHandler != null && toastRunnable != null) toastHandler.removeCallbacks(toastRunnable);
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
