package app.schafklopper;

import android.app.Activity;
import android.content.SharedPreferences;
import android.content.pm.ActivityInfo;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.ValueCallback;
import android.webkit.WebSettings;
import android.webkit.WebView;
import org.json.JSONObject;

public class MainActivity extends Activity {
    private WebView web;
    private Updater updater;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (getResources().getConfiguration().smallestScreenWidthDp < 600) {
            setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);
        }
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        web = new WebView(this);
        updater = new Updater(this, new Updater.Meldung() {
            @Override
            public void sende(String status, String name, String text) {
                final String js = "window.onUpdate && onUpdate(" + JSONObject.quote(status) + "," + JSONObject.quote(name) + "," + JSONObject.quote(text) + ")";
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() { if (web != null) web.evaluateJavascript(js, null); }
                });
            }
        });
        web.setBackgroundColor(Color.rgb(255, 201, 60));
        web.setOverScrollMode(View.OVER_SCROLL_NEVER);
        web.setHapticFeedbackEnabled(false);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setTextZoom(100);
        s.setAllowFileAccess(true);
        web.addJavascriptInterface(new Bars(), "Native");
        setContentView(web);
        web.loadUrl(updater.startAdresse());
    }

    /** Faerbt Statusleiste und Navigationsleiste passend zum Ort im Spiel. */
    public class Bars {
        @JavascriptInterface
        public String lade(String k) { return daten().getString(k, null); }

        @JavascriptInterface
        public boolean sichere(String k, String v) { return daten().edit().putString(k, v).commit(); }

        @JavascriptInterface
        public void loesche(String k) { daten().edit().remove(k).commit(); }

        @JavascriptInterface
        public String info() { return updater.info(); }

        @JavascriptInterface
        public void setUrl(String u) { updater.setUrl(u); }

        @JavascriptInterface
        public void setAuto(boolean an) { updater.setAuto(an); }

        @JavascriptInterface
        public void check() { updater.suchen(true); }

        /** Das Spiel ist fehlerfrei gestartet, jetzt darf nach Updates gesucht werden. */
        @JavascriptInterface
        public void ready() {
            updater.gestartet();
            updater.suchen(false);
        }

        @JavascriptInterface
        public void apply() {
            runOnUiThread(new Runnable() {
                @Override
                public void run() { if (web != null) web.loadUrl(updater.startAdresse()); }
            });
        }

        @JavascriptInterface
        public void bars(final String top, final String bottom, final boolean dark) {
            runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    getWindow().setStatusBarColor(Color.parseColor(top));
                    getWindow().setNavigationBarColor(Color.parseColor(bottom));
                    getWindow().getDecorView().setSystemUiVisibility(dark ? 0 : View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
                }
            });
        }
    }

    private SharedPreferences daten() { return getSharedPreferences("konten", 0); }

    @Override
    public void onBackPressed() {
        web.evaluateJavascript("window.goBack ? goBack() : false", new ValueCallback<String>() {
            @Override
            public void onReceiveValue(String handled) {
                if (!"true".equals(handled)) finish();
            }
        });
    }

    @Override
    protected void onPause() {
        web.evaluateJavascript("window.pauseGame && pauseGame()", null);
        web.onPause();
        super.onPause();
    }

    @Override
    protected void onResume() {
        super.onResume();
        web.onResume();
        updater.suchen(false);
    }

    @Override
    protected void onDestroy() {
        web.destroy();
        web = null;
        super.onDestroy();
    }
}
