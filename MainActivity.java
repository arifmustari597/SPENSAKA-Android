
package id.smpn1kasiman.cbt;

import android.app.Activity;
import android.app.DownloadManager;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.webkit.CookieManager;
import android.webkit.DownloadListener;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;

import androidx.webkit.WebViewAssetLoader;

public class MainActivity extends Activity {

    private WebView webView;
    private ValueCallback<Uri[]> filePathCallback;
    private static final int FILE_CHOOSER_REQUEST = 4102;

    private WebViewAssetLoader assetLoader;

    private boolean isAllowedHost(String host) {
        if (host == null) return false;

        return host.equals("small-sound-82d0.arifmustari597.workers.dev")
            || host.equals("appassets.androidplatform.net")
            || host.equals("forms.gle")
            || host.equals("docs.google.com")
            || host.equals("accounts.google.com")
            || host.equals("script.google.com");
    }

    private void openExternal(Uri uri) {
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW, uri);
            startActivity(intent);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this,
                "Tidak ada aplikasi untuk membuka tautan.",
                Toast.LENGTH_LONG).show();
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        webView = new WebView(this);
        setContentView(webView);

        assetLoader = new WebViewAssetLoader.Builder()
            .addPathHandler(
                "/assets/",
                new WebViewAssetLoader.AssetsPathHandler(this)
            )
            .build();

        WebSettings settings = webView.getSettings();

        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(true);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(true);
        settings.setSupportZoom(false);
        settings.setBuiltInZoomControls(false);
        settings.setDisplayZoomControls(false);
        settings.setJavaScriptCanOpenWindowsAutomatically(false);
        settings.setMixedContentMode(
            WebSettings.MIXED_CONTENT_NEVER_ALLOW
        );

        CookieManager cookies = CookieManager.getInstance();
        cookies.setAcceptCookie(true);
        cookies.setAcceptThirdPartyCookies(webView, true);

        webView.setWebViewClient(new WebViewClient() {

            @Override
            public WebResourceResponse shouldInterceptRequest(
                WebView view,
                WebResourceRequest request
            ) {
                return assetLoader.shouldInterceptRequest(
                    request.getUrl()
                );
            }

            @Override
            public boolean shouldOverrideUrlLoading(
                WebView view,
                WebResourceRequest request
            ) {
                Uri uri = request.getUrl();
                String scheme = uri.getScheme();

                if ("https".equalsIgnoreCase(scheme)
                    && isAllowedHost(uri.getHost())) {
                    return false;
                }

                if ("https".equalsIgnoreCase(scheme)
                    || "mailto".equalsIgnoreCase(scheme)
                    || "tel".equalsIgnoreCase(scheme)) {
                    openExternal(uri);
                    return true;
                }

                return true;
            }

            @Override
            public boolean shouldOverrideUrlLoading(
                WebView view,
                String url
            ) {
                Uri uri = Uri.parse(url);

                if ("https".equalsIgnoreCase(uri.getScheme())
                    && isAllowedHost(uri.getHost())) {
                    return false;
                }

                if ("https".equalsIgnoreCase(uri.getScheme())
                    || "mailto".equalsIgnoreCase(uri.getScheme())
                    || "tel".equalsIgnoreCase(uri.getScheme())) {
                    openExternal(uri);
                }

                return true;
            }
        });

        webView.setWebChromeClient(new WebChromeClient() {

            @Override
            public boolean onShowFileChooser(
                WebView view,
                ValueCallback<Uri[]> callback,
                FileChooserParams params
            ) {
                if (filePathCallback != null) {
                    filePathCallback.onReceiveValue(null);
                }

                filePathCallback = callback;

                Intent intent = params.createIntent();

                try {
                    startActivityForResult(
                        intent,
                        FILE_CHOOSER_REQUEST
                    );
                } catch (ActivityNotFoundException e) {
                    filePathCallback = null;

                    Toast.makeText(
                        MainActivity.this,
                        "Tidak ada aplikasi pemilih file.",
                        Toast.LENGTH_LONG
                    ).show();

                    return false;
                }

                return true;
            }
        });

        webView.setDownloadListener(
            (url, userAgent, contentDisposition, mimeType,
             contentLength) -> {

                try {
                    DownloadManager.Request request =
                        new DownloadManager.Request(Uri.parse(url));

                    request.setMimeType(mimeType);
                    request.addRequestHeader(
                        "User-Agent", userAgent
                    );

                    String cookie = CookieManager.getInstance()
                        .getCookie(url);

                    if (cookie != null) {
                        request.addRequestHeader("Cookie", cookie);
                    }

                    request.setNotificationVisibility(
                        DownloadManager.Request
                            .VISIBILITY_VISIBLE_NOTIFY_COMPLETED
                    );

                    request.setDestinationInExternalPublicDir(
                        Environment.DIRECTORY_DOWNLOADS,
                        "CBT_" + System.currentTimeMillis()
                    );

                    DownloadManager manager =
                        (DownloadManager) getSystemService(
                            DOWNLOAD_SERVICE
                        );

                    manager.enqueue(request);

                    Toast.makeText(
                        this,
                        "Unduhan dimulai.",
                        Toast.LENGTH_SHORT
                    ).show();

                } catch (Exception e) {
                    Toast.makeText(
                        this,
                        "Unduhan gagal: " + e.getMessage(),
                        Toast.LENGTH_LONG
                    ).show();
                }
            }
        );

        if (savedInstanceState == null) {
            // Muat halaman CBT terbaru yang dibundel dari index.html,
            // guru.html, dan siswa.html pada repository ini.
            // Origin HTTPS appassets menjaga koneksi Supabase tetap aman.
            webView.loadUrl(
                "https://appassets.androidplatform.net/assets/index.html"
            );
        } else {
            webView.restoreState(savedInstanceState);
        }
    }

    @Override
    protected void onActivityResult(
        int requestCode,
        int resultCode,
        Intent data
    ) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == FILE_CHOOSER_REQUEST
            && filePathCallback != null) {

            Uri[] results =
                WebChromeClient.FileChooserParams.parseResult(
                    resultCode, data
                );

            filePathCallback.onReceiveValue(results);
            filePathCallback = null;
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        webView.saveState(outState);
        super.onSaveInstanceState(outState);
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
        if (filePathCallback != null) {
            filePathCallback.onReceiveValue(null);
            filePathCallback = null;
        }

        if (webView != null) {
            webView.stopLoading();
            webView.destroy();
        }

        super.onDestroy();
    }
}
