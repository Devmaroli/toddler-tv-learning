package com.devmaroli.toddlerlearningtv;
import android.app.Activity;
import android.os.Bundle;
import android.speech.tts.TextToSpeech;
import android.speech.tts.Voice;
import android.view.KeyEvent;
import android.view.View;
import android.webkit.JavascriptInterface;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.webkit.ValueCallback;
import java.util.Locale;
import java.util.Set;

public final class MainActivity extends Activity {
    private static final String PAGE = "file:///android_asset/index.html";
    private WebView web;
    private TextToSpeech speech;
    private volatile boolean speechReady;
    private volatile boolean speechFailed;
    private String pendingLine;
    private boolean firstLesson = true;
    private boolean pageReady;
    private boolean stopped;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        web = new WebView(this);
        web.setBackgroundColor(0xFFFFF9EE);
        web.setFocusable(true);
        web.setFocusableInTouchMode(true);
        web.setOverScrollMode(View.OVER_SCROLL_NEVER);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setTextZoom(100);
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(false);
        s.setAllowFileAccessFromFileURLs(false);
        s.setAllowUniversalAccessFromFileURLs(false);
        s.setBlockNetworkLoads(true);
        s.setSupportMultipleWindows(false);
        s.setJavaScriptCanOpenWindowsAutomatically(false);
        web.addJavascriptInterface(new SpeechBridge(), "ToddlerTvNative");
        web.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                return !PAGE.equals(request.getUrl().toString());
            }
            @Override public boolean shouldOverrideUrlLoading(WebView view, String url) {
                return !PAGE.equals(url);
            }
            @Override public void onPageFinished(WebView view, String url) {
                pageReady = PAGE.equals(url);
                if (pageReady) view.requestFocus();
            }
        });
        setContentView(web);
        immersive();
        web.loadUrl(PAGE);
        speech = new TextToSpeech(getApplicationContext(), new TextToSpeech.OnInitListener() {
            @Override public void onInit(final int status) {
                web.post(new Runnable() {
                    @Override public void run() { initSpeech(status); }
                });
            }
        });
    }

    private void immersive() {
        getWindow().getDecorView().setSystemUiVisibility(
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_FULLSCREEN |
            View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_LAYOUT_STABLE |
            View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
    }

    @Override public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) immersive();
    }

    private void initSpeech(int status) {
        if (stopped || speech == null) return;
        if (status != TextToSpeech.SUCCESS || !useEnglishVoice()) {
            speechFailed = true;
            pendingLine = null;
            return;
        }
        speech.setSpeechRate(0.85f);
        speech.setPitch(1.1f);
        // Open the audio path before the first real lesson. Android TV drops a cold utterance.
        speech.playSilentUtterance(1, TextToSpeech.QUEUE_ADD, "warmup");
        speechReady = true;
        String pending = pendingLine;
        pendingLine = null;
        if (pending != null) speakLesson(pending);
    }

    private boolean useEnglishVoice() {
        Voice best = null;
        try {
            Set<Voice> voices = speech.getVoices();
            if (voices != null) for (Voice voice : voices) {
                if (voice == null || voice.getLocale() == null) continue;
                String language = voice.getLocale().getLanguage();
                if (language == null || !language.equals("en") || voice.isNetworkConnectionRequired()) continue;
                if (voice.getFeatures() != null && voice.getFeatures().contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED)) continue;
                if (best == null || (!Locale.US.equals(best.getLocale()) && Locale.US.equals(voice.getLocale()))) best = voice;
            }
        } catch (RuntimeException ignored) {
            best = null;
        }
        if (best != null && speech.setVoice(best) == TextToSpeech.SUCCESS) return true;
        int lang = speech.setLanguage(Locale.US);
        return lang == TextToSpeech.LANG_AVAILABLE
            || lang == TextToSpeech.LANG_COUNTRY_AVAILABLE
            || lang == TextToSpeech.LANG_COUNTRY_VAR_AVAILABLE;
    }

    private void speakLesson(String line) {
        if (firstLesson) {
            // Keep the opener silent so Android TV does not swallow the first words.
            speech.playSilentUtterance(1, TextToSpeech.QUEUE_ADD, "warmup");
            speech.speak(line, TextToSpeech.QUEUE_ADD, null, "lesson");
            firstLesson = false;
            return;
        }
        speech.speak(line, TextToSpeech.QUEUE_FLUSH, null, "lesson");
    }

    public final class SpeechBridge {
        @JavascriptInterface public boolean speak(final String line) {
            if (stopped || speechFailed || line == null || !line.matches("[A-Za-z0-9 .,!-]{1,160}")) return false;
            runOnUiThread(new Runnable() {
                @Override public void run() {
                    if (stopped || speech == null || speechFailed) return;
                    if (speechReady) speakLesson(line);
                    else pendingLine = line;
                }
            });
            return true;
        }
        @JavascriptInterface public void stop() {
            runOnUiThread(new Runnable() {
                @Override public void run() {
                    pendingLine = null;
                    if (!stopped && speech != null) speech.stop();
                }
            });
        }
    }

    @Override public boolean dispatchKeyEvent(KeyEvent event) {
        String key;
        switch (event.getKeyCode()) {
            case KeyEvent.KEYCODE_DPAD_LEFT: key = "ArrowLeft"; break;
            case KeyEvent.KEYCODE_DPAD_RIGHT: key = "ArrowRight"; break;
            case KeyEvent.KEYCODE_DPAD_UP: key = "ArrowUp"; break;
            case KeyEvent.KEYCODE_DPAD_DOWN: key = "ArrowDown"; break;
            case KeyEvent.KEYCODE_DPAD_CENTER:
            case KeyEvent.KEYCODE_ENTER:
            case KeyEvent.KEYCODE_NUMPAD_ENTER:
            case KeyEvent.KEYCODE_BUTTON_A: key = "Enter"; break;
            default: return super.dispatchKeyEvent(event);
        }
        if (pageReady && event.getAction() == KeyEvent.ACTION_DOWN
                && (!"Enter".equals(key) || event.getRepeatCount() == 0)) {
            web.evaluateJavascript("document.dispatchEvent(new KeyboardEvent('keydown',{key:'"
                    + key + "',bubbles:true,cancelable:true}));", null);
        }
        return true;
    }

    @Override public void onBackPressed() {
        if (!pageReady) { finish(); return; }
        web.evaluateJavascript("window.__androidTvBack ? window.__androidTvBack() : false",
            new ValueCallback<String>() {
                @Override public void onReceiveValue(String handled) {
                    if (!"true".equals(handled) && !isFinishing()) finish();
                }
            });
    }

    @Override protected void onPause() {
        if (speech != null) speech.stop();
        super.onPause();
    }

    @Override protected void onDestroy() {
        stopped = true;
        speechReady = false;
        pendingLine = null;
        if (speech != null) speech.shutdown();
        if (web != null) {
            web.removeJavascriptInterface("ToddlerTvNative");
            web.destroy();
        }
        super.onDestroy();
    }
}
