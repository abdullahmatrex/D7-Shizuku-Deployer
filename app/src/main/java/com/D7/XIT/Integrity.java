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

    public static void showTamperedDialog(final Context ctx) {
        String title = Obf.d(ctx, "!!T_ENC!!");
        String message = Obf.d(ctx, "!!M_ENC!!");
        String openBtn = Obf.d(ctx, "!!O_ENC!!");
        String closeBtn = Obf.d(ctx, "!!C_ENC!!");
        new AlertDialog.Builder(ctx)
                .setTitle(title)
                .setMessage(message)
                .setCancelable(false)
                .setPositiveButton(openBtn, (d, w) -> {
                    try {
                        ctx.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(TG_URL))
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                    } catch (Exception ignored) {}
                    if (ctx instanceof Activity) ((Activity) ctx).finish();
                })
                .setNegativeButton(closeBtn, (d, w) -> {
                    if (ctx instanceof Activity) ((Activity) ctx).finish();
                })
                .show();
    }
}
