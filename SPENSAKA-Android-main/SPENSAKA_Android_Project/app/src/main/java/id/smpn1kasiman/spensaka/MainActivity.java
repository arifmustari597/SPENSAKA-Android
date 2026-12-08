package id.smpn1kasiman.spensaka;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.webkit.WebSettings;
import android.graphics.Color;

public class MainActivity extends Activity {
    private static final int FILE_CHOOSER_REQUEST_CODE = 1001;

    private WebView webView;
    private ValueCallback<Uri[]> pendingFileCallback;

    private static final String GURU_URL =
            "https://cbt-smpn1-kasiman.pages.dev/guru.html";

    private static final String SISWA_URL =
            "https://cbt-smpn1-kasiman.pages.dev/siswa.html";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        getWindow().setStatusBarColor(Color.rgb(20, 90, 58));

        final boolean isGuru = "guru".equals(BuildConfig.FLAVOR);

        webView = new WebView(this);
        webView.setBackgroundColor(Color.WHITE);

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(true);
        settings.setLoadsImagesAutomatically(true);
        settings.setJavaScriptCanOpenWindowsAutomatically(true);

        if (isGuru) {
            webView.setWebChromeClient(new WebChromeClient() {
                @Override
                public boolean onShowFileChooser(
                        WebView view,
                        ValueCallback<Uri[]> filePathCallback,
                        FileChooserParams fileChooserParams) {

                    // Hanya varian Guru yang membuka pemilih dokumen Android.
                    if (pendingFileCallback != null) {
                        pendingFileCallback.onReceiveValue(null);
                    }
                    pendingFileCallback = filePathCallback;

                    try {
                        Intent chooserIntent = fileChooserParams.createIntent();
                        startActivityForResult(
                                chooserIntent,
                                FILE_CHOOSER_REQUEST_CODE
                        );
                        return true;
                    } catch (ActivityNotFoundException | SecurityException exception) {
                        pendingFileCallback = null;
                        filePathCallback.onReceiveValue(null);
                        return false;
                    }
                }
            });
        } else {
            // Perilaku aplikasi Siswa tetap seperti sebelumnya.
            webView.setWebChromeClient(new WebChromeClient());
        }

        webView.setWebViewClient(new WebViewClient());
        setContentView(webView);

        if (savedInstanceState != null) {
            webView.restoreState(savedInstanceState);
        } else if (isGuru) {
            webView.loadUrl(GURU_URL);
        } else {
            webView.loadUrl(SISWA_URL);
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode != FILE_CHOOSER_REQUEST_CODE) {
            return;
        }

        if (pendingFileCallback == null) {
            return;
        }

        Uri[] selectedFiles = null;
        if (resultCode == Activity.RESULT_OK && data != null) {
            if (data.getClipData() != null) {
                int count = data.getClipData().getItemCount();
                selectedFiles = new Uri[count];
                for (int i = 0; i < count; i++) {
                    selectedFiles[i] = data.getClipData().getItemAt(i).getUri();
                }
            } else if (data.getData() != null) {
                selectedFiles = new Uri[]{data.getData()};
            }
        }

        // Mengirim URI terpilih ke input file di halaman web. Jika dibatalkan,
        // null dikirim agar WebView tidak terus menunggu pilihan file.
        pendingFileCallback.onReceiveValue(selectedFiles);
        pendingFileCallback = null;
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        if (webView != null) {
            webView.saveState(outState);
        }
    }

    @Override
    public void onBackPressed() {
        if (webView != null && webView.canGoBack()) {
            webView.goBack();
        } else {
            super.onBackPressed();
        }
    }

    @Override
    protected void onDestroy() {
        if (pendingFileCallback != null) {
            pendingFileCallback.onReceiveValue(null);
            pendingFileCallback = null;
        }
        if (webView != null) {
            webView.destroy();
        }
        super.onDestroy();
    }
}
