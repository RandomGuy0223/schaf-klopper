package app.schafklopper;

import android.app.Activity;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.util.Base64;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import org.json.JSONObject;

/** Laedt neue Spielversionen und legt sie im privaten Speicher der App ab. */
final class Updater {
    interface Meldung { void sende(String status, String name, String text); }

    private static final String START = "file:///android_asset/index.html";
    private static final int MAX = 8 * 1024 * 1024;
    private final Activity app;
    private final SharedPreferences p;
    private final Meldung meldung;
    private boolean laeuft;
    private long zuletzt;

    Updater(Activity app, Meldung meldung) {
        this.app = app;
        this.meldung = meldung;
        this.p = app.getSharedPreferences("update", 0);
    }

    private PackageInfo paket(int flags) throws PackageManager.NameNotFoundException {
        return app.getPackageManager().getPackageInfo(app.getPackageName(), flags);
    }

    int apkCode() {
        try { return paket(0).versionCode; } catch (Exception e) { return 0; }
    }

    private File datei(int code) { return new File(app.getFilesDir(), "spiel-" + code + ".html"); }

    /** Neueste intakte Version. Startet ein Update zweimal nicht richtig, faellt die App auf die APK Version zurueck. */
    String startAdresse() {
        int code = p.getInt("code", 0);
        if (code <= apkCode() || !datei(code).exists()) return START;
        int versuche = p.getInt("versuche", 0);
        if (versuche >= 2) {
            p.edit().putInt("kaputt", code).putInt("code", 0).putInt("versuche", 0).commit();
            datei(code).delete();
            return START;
        }
        p.edit().putInt("versuche", versuche + 1).commit();
        return "file://" + datei(code).getAbsolutePath();
    }

    void gestartet() { p.edit().putInt("versuche", 0).apply(); }

    String info() {
        try {
            return new JSONObject().put("url", p.getString("url", "")).put("auto", p.getBoolean("auto", true)).put("apk", apkCode()).toString();
        } catch (Exception e) { return "{}"; }
    }

    void setUrl(String u) { if (u.isEmpty() || u.startsWith("https://")) p.edit().putString("url", u).commit(); }

    void setAuto(boolean an) { p.edit().putBoolean("auto", an).apply(); }

    synchronized void suchen(final boolean vonHand) {
        final String url = p.getString("url", "");
        long jetzt = System.currentTimeMillis();
        if (url.isEmpty() || laeuft || (!vonHand && Math.abs(jetzt - zuletzt) < 10 * 60 * 1000)) return;
        laeuft = true;
        zuletzt = jetzt;
        meldung.sende("check", "", "");
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    holen(url);
                } catch (IOException e) {
                    meldung.sende("error", "", "Die Adresse ist nicht erreichbar");
                } catch (Exception e) {
                    meldung.sende("error", "", "Die Update Datei ist ungültig");
                } finally {
                    synchronized (Updater.this) { laeuft = false; }
                }
            }
        }).start();
    }

    private void holen(String url) throws Exception {
        JSONObject h = new JSONObject(new String(laden(url), "UTF-8"));
        byte[] daten = Base64.decode(h.getString("daten"), Base64.DEFAULT);
        byte[] sig = Base64.decode(h.getString("signatur"), Base64.DEFAULT);
        byte[] zert = paket(PackageManager.GET_SIGNATURES).signatures[0].toByteArray();
        if (!Pruefer.echt(daten, sig, zert)) {
            meldung.sende("error", "", "Das Update hat keine gültige Signatur");
            return;
        }
        JSONObject u = new JSONObject(new String(daten, "UTF-8"));
        int code = u.getInt("code");
        String name = u.getString("name");
        int hab = Math.max(apkCode(), p.getInt("code", 0));
        if (code <= hab || code == p.getInt("kaputt", 0)) {
            meldung.sende("none", "", "");
            return;
        }
        if (u.optInt("minApk", 0) > apkCode()) {
            meldung.sende("apk", name, "");
            return;
        }
        File neu = new File(app.getFilesDir(), "neu.tmp");
        FileOutputStream o = new FileOutputStream(neu);
        try {
            o.write(u.getString("html").getBytes("UTF-8"));
            o.getFD().sync();
        } finally { o.close(); }
        if (!neu.renameTo(datei(code))) throw new IOException("umbenennen");
        int alt = p.getInt("code", 0);
        p.edit().putInt("code", code).putInt("versuche", 0).commit();
        if (alt > 0) datei(alt).delete();
        meldung.sende("ready", name, u.optString("news", ""));
    }

    private static byte[] laden(String url) throws IOException {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(10000);
        c.setReadTimeout(20000);
        c.setUseCaches(false);
        try {
            if (c.getResponseCode() != 200) throw new IOException("Status " + c.getResponseCode());
            InputStream in = c.getInputStream();
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] b = new byte[16384];
            int n;
            while ((n = in.read(b)) > 0) {
                out.write(b, 0, n);
                if (out.size() > MAX) throw new IOException("zu gross");
            }
            return out.toByteArray();
        } finally { c.disconnect(); }
    }
}
