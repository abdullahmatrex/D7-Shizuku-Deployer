package com.D7.XIT;

import android.app.Activity;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.provider.DocumentsContract;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;

public class MainActivity extends Activity {

    TextView tvStatus, tvCountdown, tvDev, tvUpdates, tvStartDir, tvOnstartDir, tvPath;
    Button btnStart, btnPickStartDir, btnPickOnstartDir, btnShizuku;

    boolean useOnStart = false;
    boolean running = false;
    boolean rishReady = false;

    Uri startTreeUri = null;
    Uri onstartTreeUri = null;

    static final String TARGET_PATH = "/sdcard/Android/data/com.D7.shotter/files/";
    static final int REQ_PICK_START = 3001;
    static final int REQ_PICK_ONSTART = 3002;

    private static boolean telegramOpened = false;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_main);

        tvStatus = findViewById(R.id.tvStatus);
        tvCountdown = findViewById(R.id.tvCountdown);
        tvDev = findViewById(R.id.tvDev);
        tvUpdates = findViewById(R.id.tvUpdates);
        tvStartDir = findViewById(R.id.tvStartDir);
        tvOnstartDir = findViewById(R.id.tvOnstartDir);
        tvPath = findViewById(R.id.tvPath);
        btnStart = findViewById(R.id.btnStart);
        btnPickStartDir = findViewById(R.id.btnPickStartDir);
        btnPickOnstartDir = findViewById(R.id.btnPickOnstartDir);
        btnShizuku = findViewById(R.id.btnShizuku);

        tvPath.setText("مسار الحقن: " + TARGET_PATH);

        tvDev.setOnClickListener(v -> openUrl("https://t.me/abod_7ro"));
        tvUpdates.setOnClickListener(v -> openUrl("https://t.me/D7Comunity"));
        btnStart.setOnClickListener(v -> handleStart());
        btnPickStartDir.setOnClickListener(v -> pickFolder(REQ_PICK_START));
        btnPickOnstartDir.setOnClickListener(v -> pickFolder(REQ_PICK_ONSTART));
        btnShizuku.setOnClickListener(v -> checkShizuku());

        prepareRish();
        updateStartBtn();

        if (!telegramOpened) {
            telegramOpened = true;
            openUrl("https://t.me/D7Comunity");
        }
    }

    void pickFolder(int req) {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
        startActivityForResult(i, req);
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (res != RESULT_OK || data == null || data.getData() == null) return;

        Uri treeUri = data.getData();
        try {
            getContentResolver().takePersistableUriPermission(treeUri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION);
        } catch (Exception ignored) {}

        String name = getTreeName(treeUri);

        if (req == REQ_PICK_START) {
            startTreeUri = treeUri;
            tvStartDir.setText("✓ " + name);
            if (onstartTreeUri == null) {
                Toast.makeText(this, "الآن اختر مجلد ON START", Toast.LENGTH_LONG).show();
                pickFolder(REQ_PICK_ONSTART);
            }
        } else if (req == REQ_PICK_ONSTART) {
            onstartTreeUri = treeUri;
            tvOnstartDir.setText("✓ " + name);
        }
        updateStartBtn();
    }

    String getTreeName(Uri uri) {
        try {
            String id = DocumentsContract.getTreeDocumentId(uri);
            int idx = id.indexOf(':');
            return idx >= 0 ? id.substring(idx + 1) : id;
        } catch (Exception e) {
            return uri.toString();
        }
    }

    void updateStartBtn() {
        boolean ready = (startTreeUri != null && onstartTreeUri != null);
        btnStart.setEnabled(ready);
        btnStart.setAlpha(ready ? 1f : 0.4f);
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
        if (!shizukuInstalled()) {
            tvStatus.setText("❌ Shizuku غير مثبت");
            return;
        }
        new Thread(() -> {
            try {
                String out = execRish("id");
                if (out != null && out.contains("uid=2000")) {
                    runOnUiThread(() -> tvStatus.setText("✅ Shizuku شغال — جاهز"));
                } else {
                    runOnUiThread(() -> tvStatus.setText("⚠️ افتح Shizuku Manager"));
                }
            } catch (Exception e) {
                runOnUiThread(() -> tvStatus.setText("⚠️ افتح Shizuku Manager"));
            }
        }).start();
    }

    boolean shizukuInstalled() {
        try {
            getPackageManager().getPackageInfo("moe.shizuku.manager", 0);
            return true;
        } catch (Exception e) {
            try {
                getPackageManager().getPackageInfo("moe.shizuku.privileged.api", 0);
                return true;
            } catch (Exception e2) {
                return false;
            }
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
        if (startTreeUri == null || onstartTreeUri == null) {
            Toast.makeText(this, "اختر المجلدين أولاً", Toast.LENGTH_SHORT).show();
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
        Uri tree = useOnStart ? onstartTreeUri : startTreeUri;
        if (tree == null) { resetBtn(); return; }
        new Thread(() -> {
            try {
                execRish("mkdir -p '" + TARGET_PATH + "'");
                int ok = copyFolderRecursive(tree, TARGET_PATH);
                final int okF = ok;
                runOnUiThread(() -> {
                    Toast.makeText(this, "✅ تم رفع " + okF + " ملف", Toast.LENGTH_LONG).show();
                    tvStatus.setText("✅ تم → " + TARGET_PATH);
                    useOnStart = !useOnStart;
                    btnStart.setText(useOnStart ? "ON START" : "START");
                    resetBtn();
                });
            } catch (Exception e) {
                runOnUiThread(() -> { tvStatus.setText("❌ " + e.getMessage()); resetBtn(); });
            }
        }).start();
    }

    int copyFolderRecursive(Uri treeUri, String targetDir) throws Exception {
        int count = 0;
        String treeId = DocumentsContract.getTreeDocumentId(treeUri);
        Uri children = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, treeId);
        Cursor c = getContentResolver().query(children, new String[]{
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_MIME_TYPE
        }, null, null, null);
        if (c == null) return 0;
        while (c.moveToNext()) {
            String id = c.getString(0);
            String name = c.getString(1);
            String mime = c.getString(2);
            if ("vnd.android.document/directory".equals(mime)) {
                String subDir = targetDir + name + "/";
                execRish("mkdir -p '" + subDir + "'");
                Uri subUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, id);
                count += copyFolderRecursive(subUri, subDir);
            } else {
                Uri fileUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, id);
                File tmp = new File(getCacheDir(), name);
                InputStream in = getContentResolver().openInputStream(fileUri);
                OutputStream out = new FileOutputStream(tmp);
                byte[] buf = new byte[8192];
                int n;
                while ((n = in.read(buf)) != -1) out.write(buf, 0, n);
                out.close();
                in.close();
                execRish("cp -f '" + tmp.getAbsolutePath() + "' '" + targetDir + name + "'");
                execRish("chmod 644 '" + targetDir + name + "'");
                tmp.delete();
                count++;
            }
        }
        c.close();
        return count;
    }

    void resetBtn() {
        btnStart.setEnabled(true);
        running = false;
        tvCountdown.setVisibility(View.GONE);
        updateStartBtn();
    }

    void openUrl(String url) {
        try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url))); } catch (Exception ignored) {}
    }
}
