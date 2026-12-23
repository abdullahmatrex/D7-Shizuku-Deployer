package com.D7.XIT;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;

public class Integrity {
    private static final String TG_URL = "https://t.me/D7Comunity";

    public static boolean verifyPackage(Context ctx) {
        return ctx.getPackageName().equals("com.D7.XIT");
    }

    public static void blockAndExit(final Context ctx) {
        String title = Obf.d(ctx, "UIUcw9rcPVn9Fa4EGYxEQcf/qP73y3UA23yeDavtaI8b");
        String message = Obf.d(ctx, "a5hknLr0PVjcFJkEHYxaubec+62tWo1ysyENDITsW48dxjb15oqaoKNuxFSXjEi5pp3WrICi/PiyDvRc97Y73WqmZatCiphZ/e3EWW/hNc7H9FGslaPfANuE9FH3vDr8a5dlrkxZF1jWFJgFJo1pQcfiqPD2/I1rsgr1fQ7sRY42xw300YqYWfEVtPxu0TTnP5zzrami8gDAfasMiQ7oP8ZrzF9YfDL0VaB48/Njrg5yMB8dWwM=");
        String openBtn = Obf.d(ctx, "a55khrr+PVjcFJkFNY1rubid2A==");
        String closeBtn = Obf.d(ctx, "arpklrvXxSeiTw==");
        new AlertDialog.Builder(ctx)
                .setTitle(title)
                .setMessage(message)
                .setCancelable(false)
                .setPositiveButton(openBtn, (d, w) -> {
                    try {
                        ctx.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(TG_URL))
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                    } catch (Exception ignored) {}
                    if (ctx instanceof Activity) {
                        ((Activity) ctx).finishAffinity();
                        android.os.Process.killProcess(android.os.Process.myPid());
                    }
                })
                .setNegativeButton(closeBtn, (d, w) -> {
                    if (ctx instanceof Activity) {
                        ((Activity) ctx).finishAffinity();
                        android.os.Process.killProcess(android.os.Process.myPid());
                    }
                })
                .show();
    }
}
