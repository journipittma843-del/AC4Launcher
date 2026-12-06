package com.dsh.ac4;

import android.content.Context;
import android.os.Environment;
import java.io.*;

public final class Core {
    public static final String TID = "010044700DEB0000";
    private Core() {}

    public static File gameRoot(Context c) {
        File base = c.getExternalFilesDir(null);
        if (base == null) base = new File(c.getFilesDir(), "ext");
        return new File(new File(base, "games"), TID);
    }

    /** 记住用户手动选的镜像（SAF），绕开权限问题 */
    public static void saveUri(android.content.Context c, String uri) {
        c.getSharedPreferences("cfg", 0).edit().putString("romfs_uri", uri).apply();
    }
    public static String savedUri(android.content.Context c) {
        return c.getSharedPreferences("cfg", 0).getString("romfs_uri", "");
    }

    /** 自动找镜像：不限扩展名，只认 DMROMFS1 魔数；多扫几处常见目录 */
    public static File romfs() {
        File sd = Environment.getExternalStorageDirectory();
        File[] dirs = {
                sd,
                new File(sd, "Download"),
                new File(sd, "Download/QuarkDownloads"),
                new File(sd, "Documents"),
                new File(sd, "下载"),
                new File(sd, "AC4Launcher"),
                new File(sd, "Android/media")
        };
        for (File d : dirs) {
            if (d == null || !d.isDirectory()) continue;
            File hit = scanDir(d, 0, 2);
            if (hit != null) return hit;
        }
        return null;
    }

    private static File scanDir(File dir, int depth, int maxDepth) {
        File[] fs = dir.listFiles();
        if (fs == null) return null;
        // 先看本层
        for (File f : fs) {
            if (f.isFile() && f.length() > 1L << 30 && valid(f)) return f;   // >1GB 且魔数对
        }
        if (depth >= maxDepth) return null;
        for (File f : fs) {
            if (f.isDirectory() && !f.getName().startsWith(".")) {
                File hit = scanDir(f, depth + 1, maxDepth);
                if (hit != null) return hit;
            }
        }
        return null;
    }

    static boolean valid(File f) {
        try (FileInputStream in = new FileInputStream(f)) {
            byte[] b = new byte[8];
            return in.read(b) == 8 && "DMROMFS1".equals(new String(b, "US-ASCII"));
        } catch (Throwable t) { return false; }
    }

    public static boolean engineBundled(Context c) {
        try {
            return new File(c.getApplicationInfo().nativeLibraryDir,
                    "libdmhost_010044700DEB0000.so").isFile();
        } catch (Throwable t) { return false; }
    }

    public static void launchParam(Context c, String lang, String sound) {
        try {
            if ("zh-Hans".equals(lang)) lang = "zh-CN";
            File f = new File(c.getFilesDir(), "black-flag-launch-" + lang + ".bin");
            String body = "/launcher:off /gamesoundlanguage:" + sound
                    + " /gamemenulanguage:" + lang + " /gamerewardsPurchased:0";
            try (FileOutputStream o = new FileOutputStream(f)) {
                o.write(body.getBytes("US-ASCII")); o.write(0);
            }
            android.system.Os.setenv("DM_LANG", "en".equals(lang) ? "en-US" : lang, true);
            android.system.Os.setenv("DM_LAUNCH_PARAM", f.getAbsolutePath(), true);
        } catch (Throwable ignored) {}
    }

    public static void defaults(File f) {
        try (BufferedReader r = new BufferedReader(new FileReader(f))) {
            String line;
            while ((line = r.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty() || line.startsWith("#") || !line.contains("=")) continue;
                int i = line.indexOf('=');
                android.system.Os.setenv(line.substring(0, i).trim(), line.substring(i + 1).trim(), true);
            }
        } catch (Throwable ignored) {}
    }

    /** 从移植包 APK 里解出 assets/game/** 到游戏目录 */
    public static void importFromApk(android.content.Context c, android.net.Uri apk,
                                     Progress p) throws Exception {
        File root = gameRoot(c);
        if (!root.isDirectory() && !root.mkdirs()) throw new java.io.IOException("mkdir");
        java.io.InputStream in = c.getContentResolver().openInputStream(apk);
        if (in == null) throw new java.io.IOException("open apk");
        java.util.zip.ZipInputStream zi = new java.util.zip.ZipInputStream(
                new java.io.BufferedInputStream(in, 1 << 20));
        byte[] buf = new byte[1 << 20];
        int files = 0, total = 88628 + 40;
        java.util.zip.ZipEntry e;
        while ((e = zi.getNextEntry()) != null) {
            String name = e.getName();
            if (!name.startsWith("assets/game/") || e.isDirectory()) continue;
            String rel = name.substring("assets/game/".length());
            File out = new File(root, rel);
            File parent = out.getParentFile();
            if (parent != null && !parent.isDirectory()) parent.mkdirs();
            if (out.isFile() && out.length() == e.getSize() && e.getSize() > 0) {   // 跳过已存在
                files++; if (p != null) p.onProgress(files, total); continue;
            }
            try (java.io.FileOutputStream fo = new java.io.FileOutputStream(out)) {
                int n;
                while ((n = zi.read(buf)) > 0) fo.write(buf, 0, n);
            }
            files++;
            if (p != null && (files % 200 == 0)) p.onProgress(files, total);
        }
        zi.close();
        if (p != null) p.onProgress(files, files);
    }

    public interface Progress { void onProgress(int done, int total); }

    /** 运行文件自检：返回缺失项（空 = 全部就绪） */
    public static String checkData(Context c) {
        StringBuilder sb = new StringBuilder();
        File root = gameRoot(c);
        File code = new File(root, "code/main.patched.bin");
        if (!code.isFile() || code.length() < 1 << 20) sb.append("code/main.patched.bin\n");
        File sdk = new File(root, "code/sdk.patched.bin");
        if (!sdk.isFile() || sdk.length() < 1 << 20) sb.append("code/sdk.patched.bin\n");
        File spv = new File(root, "spv");
        File[] spvList = spv.listFiles();
        if (spvList == null || spvList.length < 1000) sb.append("spv/（着色器目录）\n");
        File drv = new File(root, "driver/libvulkan_freedreno.so");
        if (!drv.isFile()) sb.append("driver/libvulkan_freedreno.so\n");
        return sb.toString();
    }

    private static int sSpv = -1;
    private static String sMiss = null;

    /** 着色器数量：缓存，避免在 UI 线程 listFiles 8.8 万个文件 */
    public static int spvCount(Context c) {
        if (sSpv >= 0) return sSpv;
        File[] fs = new File(gameRoot(c), "spv").listFiles();
        sSpv = fs == null ? 0 : fs.length;
        return sSpv;
    }

    public static String checkDataCached(Context c) {
        if (sMiss == null) sMiss = checkData(c);
        return sMiss;
    }

    public static void resetCache() { sSpv = -1; sMiss = null; }
    public static boolean checked() { return sMiss != null; }

    public static File saves(Context c) { return new File(c.getFilesDir(), "saves"); }
    public static File backups() {
        return new File(Environment.getExternalStorageDirectory(), "AC4Launcher/saves");
    }

    public static int count(File f) {
        if (f == null) return 0;
        if (f.isFile()) return 1;
        int n = 0; File[] fs = f.listFiles();
        if (fs != null) for (File x : fs) n += count(x);
        return n;
    }

    public static void copy(File src, File dst) throws IOException {
        if (src.isFile()) {
            File p = dst.getParentFile();
            if (p != null && !p.isDirectory()) p.mkdirs();
            try (FileInputStream in = new FileInputStream(src); FileOutputStream out = new FileOutputStream(dst)) {
                byte[] b = new byte[1 << 16]; int n;
                while ((n = in.read(b)) > 0) out.write(b, 0, n);
            }
            return;
        }
        if (!dst.isDirectory() && !dst.mkdirs()) throw new IOException("mkdir");
        File[] fs = src.listFiles();
        if (fs != null) for (File f : fs) copy(f, new File(dst, f.getName()));
    }

    public static void rm(File f) {
        if (f == null) return;
        File[] fs = f.listFiles();
        if (fs != null) for (File c : fs) rm(c);
        f.delete();
    }
}
