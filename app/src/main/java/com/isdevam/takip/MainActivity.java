package com.isdevam.takip;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.print.PrintAttributes;
import android.print.PrintDocumentAdapter;
import android.print.PrintManager;
import android.view.View;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import androidx.core.content.FileProvider;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

public class MainActivity extends Activity {

    private static final int REQ_SAVE = 11;
    private static final int REQ_OPEN = 12;
    private static final int REQ_NOTIF = 13;

    private WebView webView;
    private WebView printView;
    private SharedPreferences prefs;
    private String pendingSaveText;

    @SuppressLint({"SetJavaScriptEnabled", "AddJavascriptInterface"})
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = getSharedPreferences(Reminder.PREFS, MODE_PRIVATE);
        Reminder.createChannel(this);

        webView = new WebView(this);
        webView.setBackgroundColor(0xFFF4F6FB);
        WebSettings s = webView.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(false);
        s.setTextZoom(100);
        webView.addJavascriptInterface(new Bridge(), "AndroidApp");
        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                Uri u = request.getUrl();
                if ("file".equals(u.getScheme())) return false;
                try {
                    startActivity(new Intent(Intent.ACTION_VIEW, u));
                } catch (Exception ignored) {
                }
                return true;
            }
        });
        setContentView(webView);

        if (savedInstanceState != null) {
            webView.restoreState(savedInstanceState);
        } else {
            webView.loadUrl("file:///android_asset/index.html");
        }
        Reminder.schedule(this);
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        webView.saveState(outState);
    }

    @Override
    protected void onResume() {
        super.onResume();
        js("window.onAppResume&&window.onAppResume()");
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        js("window.onThemeChange&&window.onThemeChange()");
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onBackPressed() {
        webView.evaluateJavascript("(window.onAndroidBack&&window.onAndroidBack())?'1':'0'", value -> {
            if (!"\"1\"".equals(value)) {
                finish();
            }
        });
    }

    private void js(String code) {
        if (webView != null) webView.post(() -> webView.evaluateJavascript(code, null));
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_SAVE) {
            String text = pendingSaveText;
            pendingSaveText = null;
            if (resultCode != RESULT_OK || data == null || data.getData() == null || text == null) return;
            try (OutputStream os = getContentResolver().openOutputStream(data.getData(), "wt")) {
                if (os == null) throw new Exception("akış yok");
                os.write(text.getBytes(StandardCharsets.UTF_8));
                js("window.onNative&&window.onNative('saved')");
            } catch (Exception e) {
                js("window.onNative&&window.onNative('savefail')");
            }
        } else if (requestCode == REQ_OPEN) {
            if (resultCode != RESULT_OK || data == null || data.getData() == null) return;
            try (InputStream is = getContentResolver().openInputStream(data.getData())) {
                if (is == null) throw new Exception("akış yok");
                ByteArrayOutputStream bo = new ByteArrayOutputStream();
                byte[] buf = new byte[8192];
                int n;
                int total = 0;
                while ((n = is.read(buf)) > 0) {
                    total += n;
                    if (total > 5 * 1024 * 1024) throw new Exception("çok büyük");
                    bo.write(buf, 0, n);
                }
                String text = new String(bo.toByteArray(), StandardCharsets.UTF_8);
                js("window.onFilePicked&&window.onFilePicked(" + JSONObject.quote(text) + ")");
            } catch (Exception e) {
                js("window.onFilePicked&&window.onFilePicked('')");
            }
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_NOTIF) js("window.onNative&&window.onNative('notif')");
    }

    private void printHtml(String title, String html) {
        printView = new WebView(this);
        printView.getSettings().setJavaScriptEnabled(false);
        printView.setWebViewClient(new WebViewClient() {
            private boolean done = false;

            @Override
            public void onPageFinished(WebView view, String url) {
                if (done) return;
                done = true;
                PrintManager pm = (PrintManager) getSystemService(PRINT_SERVICE);
                PrintDocumentAdapter adapter = view.createPrintDocumentAdapter(title);
                PrintAttributes attrs = new PrintAttributes.Builder()
                        .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
                        .build();
                pm.print(title, adapter, attrs);
            }
        });
        printView.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null);
    }

    private class Bridge {
        @JavascriptInterface
        public String load() {
            return prefs.getString(Reminder.KEY_DATA, "");
        }

        @JavascriptInterface
        public void save(String json) {
            prefs.edit().putString(Reminder.KEY_DATA, json).commit();
        }

        @JavascriptInterface
        public void share(String title, String text) {
            runOnUiThread(() -> {
                Intent i = new Intent(Intent.ACTION_SEND);
                i.setType("text/plain");
                i.putExtra(Intent.EXTRA_SUBJECT, title);
                i.putExtra(Intent.EXTRA_TEXT, text);
                startActivity(Intent.createChooser(i, title));
            });
        }

        @JavascriptInterface
        public void shareFile(String name, String mime, String text) {
            runOnUiThread(() -> {
                try {
                    File dir = new File(getCacheDir(), "disa");
                    if (!dir.exists() && !dir.mkdirs()) throw new Exception("klasör yok");
                    File f = new File(dir, safeName(name));
                    try (FileOutputStream fo = new FileOutputStream(f)) {
                        fo.write(text.getBytes(StandardCharsets.UTF_8));
                    }
                    Uri uri = FileProvider.getUriForFile(MainActivity.this, getPackageName() + ".dosyalar", f);
                    Intent i = new Intent(Intent.ACTION_SEND);
                    i.setType(mime);
                    i.putExtra(Intent.EXTRA_STREAM, uri);
                    i.putExtra(Intent.EXTRA_SUBJECT, name);
                    i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    startActivity(Intent.createChooser(i, name));
                } catch (Exception e) {
                    js("window.onNative&&window.onNative('savefail')");
                }
            });
        }

        @JavascriptInterface
        public void saveFile(String name, String mime, String text) {
            runOnUiThread(() -> {
                pendingSaveText = text;
                Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT);
                i.addCategory(Intent.CATEGORY_OPENABLE);
                i.setType(mime);
                i.putExtra(Intent.EXTRA_TITLE, safeName(name));
                try {
                    startActivityForResult(i, REQ_SAVE);
                } catch (Exception e) {
                    pendingSaveText = null;
                    js("window.onNative&&window.onNative('savefail')");
                }
            });
        }

        @JavascriptInterface
        public void openFile() {
            runOnUiThread(() -> {
                Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                i.addCategory(Intent.CATEGORY_OPENABLE);
                i.setType("*/*");
                try {
                    startActivityForResult(i, REQ_OPEN);
                } catch (Exception ignored) {
                }
            });
        }

        @JavascriptInterface
        public void printHtml(String title, String html) {
            runOnUiThread(() -> MainActivity.this.printHtml(safeName(title), html));
        }

        @JavascriptInterface
        public boolean isNight() {
            int m = getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
            return m == Configuration.UI_MODE_NIGHT_YES;
        }

        @JavascriptInterface
        @SuppressWarnings("deprecation")
        public void setDark(boolean dark) {
            runOnUiThread(() -> {
                getWindow().addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
                getWindow().setStatusBarColor(dark ? 0xFF121A36 : 0xFF1D2B53);
                int nav = dark ? 0xFF172038 : 0xFFFFFFFF;
                getWindow().setNavigationBarColor(nav);
                webView.setBackgroundColor(dark ? 0xFF0D1324 : 0xFFF4F6FB);
                View decor = getWindow().getDecorView();
                int f = decor.getSystemUiVisibility();
                if (dark) f &= ~View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
                else f |= View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
                decor.setSystemUiVisibility(f);
            });
        }

        @JavascriptInterface
        public void setReminder(boolean on, int hour, int minute, String skipJson) {
            prefs.edit()
                    .putBoolean(Reminder.KEY_ON, on)
                    .putInt(Reminder.KEY_H, hour)
                    .putInt(Reminder.KEY_M, minute)
                    .putString(Reminder.KEY_SKIP, skipJson)
                    .commit();
            Reminder.schedule(MainActivity.this);
        }

        @JavascriptInterface
        public boolean notifAllowed() {
            return Reminder.canNotify(MainActivity.this);
        }

        @JavascriptInterface
        public void requestNotif() {
            if (Build.VERSION.SDK_INT >= 33) {
                runOnUiThread(() -> {
                    if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                        requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, REQ_NOTIF);
                    } else {
                        openNotifSettings();
                    }
                });
            } else {
                runOnUiThread(MainActivity.this::openNotifSettings);
            }
        }
    }

    private void openNotifSettings() {
        try {
            Intent i = new Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS);
            i.putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, getPackageName());
            startActivity(i);
        } catch (Exception ignored) {
        }
    }

    private static String safeName(String n) {
        String s = n == null ? "dosya" : n.replaceAll("[\\\\/:*?\"<>|]", "_");
        return s.isEmpty() ? "dosya" : s;
    }
}
