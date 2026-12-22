package com.D7.XIT;

import android.content.Context;
import android.util.Base64;
import java.security.MessageDigest;

public class Obf {
    private static byte[] getKey(Context ctx) {
        try {
            String seed = ctx.getPackageName() + "::D7XIT::V4";
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return md.digest(seed.getBytes("UTF-8"));
        } catch (Exception e) { return "fallback".getBytes(); }
    }

    public static String d(Context ctx, String enc) {
        try {
            byte[] key = getKey(ctx);
            byte[] data = Base64.decode(enc, Base64.DEFAULT);
            byte[] out = new byte[data.length];
            for (int i = 0; i < data.length; i++)
                out[i] = (byte) (data[i] ^ key[i % key.length]);
            return new String(out, "UTF-8");
        } catch (Exception e) { return enc; }
    }

    public static String e(Context ctx, String plain) {
        try {
            byte[] key = getKey(ctx);
            byte[] data = plain.getBytes("UTF-8");
            byte[] out = new byte[data.length];
            for (int i = 0; i < data.length; i++)
                out[i] = (byte) (data[i] ^ key[i % key.length]);
            return Base64.encodeToString(out, Base64.NO_WRAP);
        } catch (Exception e) { return plain; }
    }
}
