package com.D7.XIT;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
public class Integrity {
    private static final String TG_URL = "https:
    public static boolean verifyPackage(Context ctx) {
        return ctx.getPackageName().equals("com.D7.XIT");
    }
    public static void showTamperedDialog(final Context ctx) {
        String title = Obf.d(ctx, "UIUcw9rcPVjRFJj8b/M05cfvqPD33Y1hsgwNDIbsRY42xxb01Yu1WfEUnw==");
        String message = Obf.d(ctx, "a5hknLr0PVjcFJkEHYxaubec+62tWo1ysyENDITsW48dxjb15oqaoKNuxFSXjEi5pp3WrICi/PiyDvRc97Y73WqmZatCiphZ/e3EWW/hNc7H9FGslaPfANuE9FH3vDr8a5dlrkxZF1jWFJgFJo1pQcfiqPD2/I1rsgr1fQ7sRY42xx/014qZWfEVtPxu0TTnP5zzrami8gDAfasMiRQ68GubZJ264MQFokfFdY1ehRVrNQJOAFUh9gfBApAZd406x3HVWBs=");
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
                    if (ctx instanceof Activity) ((Activity) ctx).finish();
                })
                .setNegativeButton(closeBtn, (d, w) -> {
                    if (ctx instanceof Activity) ((Activity) ctx).finish();
                })
                .show();
    }
}
