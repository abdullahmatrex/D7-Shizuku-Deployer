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
import java.nio.file.Files;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

public class MainActivity extends Activity {

    static final String TARGET_PATH = "/sdcard/Android/data/";

    TextView tvStatus, tvCountdown, tvDev, tvUpdates;
    Button btnStart, btnShizuku;

    boolean useOnStart = false;
    boolean running = false;
    static final String HIDDEN_DIR = "/sdcard/1dfi2j/";
    static final String DOWNLOAD_URL = "https://t.me/D7Comunity/174"; //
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
            Integrity.showTamperedDialog(this);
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

    void setStatus(String text) {
        runOnUiThread(() -> tvStatus.setText(text));
    }

    void checkFiles() {
        new Thread(() -> {
            try {
                File actDir = new File(HIDDEN_DIR + "activated");
                File deactDir = new File(HIDDEN_DIR + "deactivate");

                if (actDir.exists() && deactDir.exists()) {
                    setStatus("✅ الملفات جاهزة");
                    return;
                }

                setStatus("🔍 البحث عن assets.zip...");
                File zip = findAssetsZip();
                if (zip == null) {
                    setStatus("📥 حمّل assets.zip من القناة");
                    new Handler(Looper.getMainLooper()).postDelayed(() -> openUrl(DOWNLOAD_URL), 1500);
                    return;
                }

                File hiddenDir = new File(HIDDEN_DIR);
                hiddenDir.mkdirs();
                File hiddenZip = new File(HIDDEN_DIR + "assets.zip");

                if (!zip.getAbsolutePath().equals(hiddenZip.getAbsolutePath())) {
                    setStatus("📦 نقل assets.zip...");
                    execRish("mv '" + zip.getAbsolutePath() + "' '" + hiddenZip.getAbsolutePath() + "'");
                }

                setStatus("⏳ فك الضغط...");
                unzipJava(hiddenZip, hiddenDir);

                File foundAct = findDirRecursive(hiddenDir, FOLDER_ACTIVATED);
                if (foundAct == null) foundAct = findDirRecursive(hiddenDir, "ACTIVATED");
                if (foundAct == null) foundAct = findDirRecursive(hiddenDir, "activated");
                File foundDeact = findDirRecursive(hiddenDir, FOLDER_DEACTIVATE);
                if (foundDeact == null) foundDeact = findDirRecursive(hiddenDir, "DEACTIVATE");
                if (foundDeact == null) foundDeact = findDirRecursive(hiddenDir, "deactivate");

                if (foundAct == null || foundDeact == null) {
                    setStatus("❌ ما لقيت الملفات");
                    return;
                }

                setStatus("📦 نقل المجلدات...");
                execRish("rm -rf '" + actDir.getAbsolutePath() + "' '" + deactDir.getAbsolutePath() + "'");
                execRish("mv '" + foundAct.getAbsolutePath() + "' '" + actDir.getAbsolutePath() + "'");
                execRish("mv '" + foundDeact.getAbsolutePath() + "' '" + deactDir.getAbsolutePath() + "'");

                hiddenZip.delete();

                if (actDir.exists() && deactDir.exists()) {
                    setStatus("✅ الملفات جاهزة");
                } else {
                    setStatus("❌ فشل النسخ");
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

    void copyFile(File src, File dst) throws Exception {
        java.nio.file.Files.copy(src.toPath(), dst.toPath(),
            java.nio.file.StandardCopyOption.REPLACE_EXISTING,
            java.nio.file.StandardCopyOption.COPY_ATTRIBUTES);
    }

    void copyDirRecursive(File srcDir, File dstDir) throws Exception {
        if (!dstDir.exists()) dstDir.mkdirs();
        java.nio.file.Files.walk(srcDir.toPath()).forEach(srcPath -> {
            try {
                java.nio.file.Path dstPath = dstDir.toPath().resolve(srcDir.toPath().relativize(srcPath));
                if (java.nio.file.Files.isDirectory(srcPath)) {
                    java.nio.file.Files.createDirectories(dstPath);
                } else {
                    java.nio.file.Files.copy(srcPath, dstPath,
                        java.nio.file.StandardCopyOption.REPLACE_EXISTING,
                        java.nio.file.StandardCopyOption.COPY_ATTRIBUTES);
                }
            } catch (Exception ignored) {}
        });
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

    void checkShizuku() {
        setStatus("⏳ فحص Shizuku...");
        new Thread(() -> {
            try {
                String out = execRish("id");
                if (out != null && out.contains("uid=2000")) {
                    setStatus("✅ Shizuku شغال");
                } else {
                    setStatus("⚠️ افتح Shizuku Manager");
                }
            } catch (Exception e) {
                setStatus("⚠️ افتح Shizuku Manager");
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
            setStatus("❌ rish: " + e.getMessage());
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
        File srcDir = new File(HIDDEN_DIR + folder);
        if (!srcDir.exists()) {
            setStatus("❌ الملفات مو جاهزة");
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
                else if (ms < 15000 && ms > 14000) setStatus("⏳ التحقق من الملفات...");
                else if (ms < 5000 && ms > 4000) setStatus("⏳ الحقن على وشك...");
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

                copyDirRecursive(new File(HIDDEN_DIR + folder), new File(TARGET_PATH));

                String lsOut = execRish("ls -1 '" + TARGET_PATH + "' 2>/dev/null");
                int actualFiles = 0;
                if (lsOut != null && !lsOut.trim().isEmpty()) {
                    actualFiles = lsOut.trim().split("\n").length;
                }

                int sourceCount = countFiles(new File(HIDDEN_DIR + folder));

                boolean hiddenOk = new File(HIDDEN_DIR + "activated").exists()
                        && new File(HIDDEN_DIR + "deactivate").exists();

                final int finalActual = actualFiles;
                final int finalSource = sourceCount;
                final boolean finalHidden = hiddenOk;

                runOnUiThread(() -> {
                    if (finalActual >= finalSource && finalSource > 0 && finalHidden) {
                        Toast.makeText(this, "✅ تم الحقن بنجاح (" + finalActual + " ملف)", Toast.LENGTH_LONG).show();
                        setStatus("✅ تم الحقن (" + finalActual + " ملف)");
                        useOnStart = !useOnStart;
                        btnStart.setText(useOnStart ? "ON START" : "START");
                    } else if (finalActual > 0) {
                        Toast.makeText(this, "⚠️ حقن جزئي (" + finalActual + "/" + finalSource + ")", Toast.LENGTH_LONG).show();
                        setStatus("⚠️ حقن جزئي (" + finalActual + "/" + finalSource + ")");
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

    int countFiles(File dir) {
        int count = 0;
        File[] files = dir.listFiles();
        if (files != null) {
            for (File f : files) {
                if (f.isDirectory()) count += countFiles(f);
                else count++;
            }
        }
        return count;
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
