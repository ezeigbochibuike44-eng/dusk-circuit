package com.chibuike.duskcircuit;

import android.app.Activity;
import android.os.Bundle;
import android.view.View;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebSettings;
import android.webkit.WebView;
import org.json.JSONObject;

/** Full-screen landscape shell around the game in assets/index.html. */
public class MainActivity extends Activity {
    private WebView web;
    private Link link;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        web = new WebView(this);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        link = new Link((type, data) -> web.post(() -> web.evaluateJavascript(
                "window.onNet&&onNet(" + JSONObject.quote(type) + "," + JSONObject.quote(data) + ")", null)));
        web.addJavascriptInterface(new Net(), "Net");
        setContentView(web);
        web.loadUrl("file:///android_asset/index.html");
    }

    /** Methods the game can call. */
    private class Net {
        @JavascriptInterface public void host() { link.host(); }
        @JavascriptInterface public void join(String ip) { link.join(ip); }
        @JavascriptInterface public void find() { link.find(); }
        @JavascriptInterface public void send(String line) { link.send(line); }
        @JavascriptInterface public void close() { link.close(); }
        @JavascriptInterface public void exit() { runOnUiThread(MainActivity.this::finish); }
    }

    @Override
    public void onWindowFocusChanged(boolean focused) {
        super.onWindowFocusChanged(focused);
        if (focused) getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
    }

    @Override protected void onPause() { super.onPause(); web.onPause(); }
    @Override protected void onResume() { super.onResume(); web.onResume(); }
    @Override public void onBackPressed() { web.evaluateJavascript("window.onBack&&onBack()", null); }

    @Override
    protected void onDestroy() {
        link.close();
        web.destroy();
        super.onDestroy();
    }
}
