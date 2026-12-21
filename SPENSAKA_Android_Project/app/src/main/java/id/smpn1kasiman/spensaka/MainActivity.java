
package id.smpn1kasiman.spensaka;

import android.app.Activity;
import android.os.Bundle;
import android.Manifest;
import android.content.pm.PackageManager;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.webkit.WebChromeClient;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.webkit.WebSettings;
import android.webkit.ValueCallback;
import android.webkit.PermissionRequest;
import android.graphics.Color;

public class MainActivity extends Activity {

    private static final int CAMERA_PERMISSION_REQUEST = 100;
    private static final int FILE_CHOOSER_REQUEST_CODE = 1001;

    private WebView webView;
    private PermissionRequest pendingRequest;
    private ValueCallback<Uri[]> pendingFileCallback;

    private static final String GURU_URL =
            "https://cbt-smpn1-kasiman.pages.dev/guru.html";

    private static final String SISWA_URL =
            "https://cbt-smpn1-kasiman.pages.dev/siswa.html";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        getWindow().setStatusBarColor(Color.rgb(20, 90, 58));

        webView = new WebView(this);
        webView.setBackgroundColor(Color.WHITE);

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(true);
        settings.setLoadsImagesAutomatically(true);
        settings.setJavaScriptCanOpenWindowsAutomatically(true);

        webView.setWebChromeClient(new WebChromeClient() {

            // PEMILIHAN FILE ANDROID
            @Override
            public boolean onShowFileChooser(
                    WebView view,
                    ValueCallback<Uri[]> filePathCallback,
                    FileChooserParams fileChooserParams) {

                if (pendingFileCallback != null) {
                    pendingFileCallback.onReceiveValue(null);
                }

                pendingFileCallback = filePathCallback;

                // Utamakan File Manager Android.
                Intent documentIntent =
                        new Intent(Intent.ACTION_OPEN_DOCUMENT);

                documentIntent.addCategory(Intent.CATEGORY_OPENABLE);
                documentIntent.setType("*/*");

                documentIntent.addFlags(
                        Intent.FLAG_GRANT_READ_URI_PERMISSION);

                if (fileChooserParams != null &&
                        fileChooserParams.getMode() ==
                        FileChooserParams.MODE_OPEN_MULTIPLE) {

                    documentIntent.putExtra(
                            Intent.EXTRA_ALLOW_MULTIPLE, true);
                }

                try {
                    startActivityForResult(
                            documentIntent,
                            FILE_CHOOSER_REQUEST_CODE);
                    return true;

                } catch (ActivityNotFoundException |
                         SecurityException e) {

                    // Cadangan jika File Manager tidak tersedia.
                    try {
                        Intent contentIntent =
                                new Intent(Intent.ACTION_GET_CONTENT);

                        contentIntent.addCategory(
                                Intent.CATEGORY_OPENABLE);

                        contentIntent.setType("*/*");

                        contentIntent.addFlags(
                                Intent.FLAG_GRANT_READ_URI_PERMISSION);

                        if (fileChooserParams != null &&
                                fileChooserParams.getMode() ==
                                FileChooserParams.MODE_OPEN_MULTIPLE) {

                            contentIntent.putExtra(
                                    Intent.EXTRA_ALLOW_MULTIPLE, true);
                        }

                        startActivityForResult(
                                contentIntent,
                                FILE_CHOOSER_REQUEST_CODE);

                        return true;

                    } catch (ActivityNotFoundException |
                             SecurityException ex) {

                        pendingFileCallback.onReceiveValue(null);
                        pendingFileCallback = null;
                        return true;
                    }
                }
            }

            // IZIN KAMERA TETAP DIPERTAHANKAN
            @Override
            public void onPermissionRequest(PermissionRequest request) {

                runOnUiThread(() -> {

                    if (webView == null || request == null) {
                        return;
                    }

                    String pageUrl = webView.getUrl();
                    Uri origin = request.getOrigin();

                    String requestHost =
                            origin != null ? origin.getHost() : null;

                    String scheme =
                            origin != null ? origin.getScheme() : null;

                    if (pageUrl == null ||
                            requestHost == null ||
                            !"https".equals(scheme) ||
                            !requestHost.equals(
                                    Uri.parse(pageUrl).getHost())) {

                        request.deny();
                        return;
                    }

                    boolean videoRequested = false;

                    for (String resource : request.getResources()) {
                        if (PermissionRequest.RESOURCE_VIDEO_CAPTURE
                                .equals(resource)) {
                            videoRequested = true;
                        }
                    }

                    if (!videoRequested) {
                        request.deny();
                        return;
                    }

                    if (checkSelfPermission(
                            Manifest.permission.CAMERA) ==
                            PackageManager.PERMISSION_GRANTED) {

                        request.grant(new String[]{
                                PermissionRequest.RESOURCE_VIDEO_CAPTURE
                        });

                    } else {
                        pendingRequest = request;

                        requestPermissions(
                                new String[]{
                                        Manifest.permission.CAMERA
                                },
                                CAMERA_PERMISSION_REQUEST);
                    }
                });
            }

            @Override
            public void onPermissionRequestCanceled(
                    PermissionRequest request) {

                if (pendingRequest == request) {
                    pendingRequest = null;
                }
            }
        });

        webView.setWebViewClient(new WebViewClient());

        setContentView(webView);

        if (savedInstanceState != null) {
            webView.restoreState(savedInstanceState);
        } else {
            String flavor = BuildConfig.FLAVOR;

            if ("guru".equals(flavor)) {
                webView.loadUrl(GURU_URL);
            } else {
                webView.loadUrl(SISWA_URL);
            }
        }
    }

    // MENERIMA HASIL PEMILIHAN FILE
    @Override
    protected void onActivityResult(
            int requestCode,
            int resultCode,
            Intent data) {

        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode != FILE_CHOOSER_REQUEST_CODE) {
            return;
        }

        if (pendingFileCallback == null) {
            return;
        }

        Uri[] results = null;

        if (resultCode == Activity.RESULT_OK && data != null) {

            if (data.getClipData() != null) {

                int count = data.getClipData().getItemCount();
                results = new Uri[count];

                for (int i = 0; i < count; i++) {
                    results[i] =
                            data.getClipData().getItemAt(i).getUri();
                }

            } else if (data.getData() != null) {

                results = new Uri[]{
                        data.getData()
                };
            }
        }

        pendingFileCallback.onReceiveValue(results);
        pendingFileCallback = null;
    }

    // HASIL IZIN KAMERA
    @Override
    public void onRequestPermissionsResult(
            int requestCode,
            String[] permissions,
            int[] grantResults) {

        super.onRequestPermissionsResult(
                requestCode, permissions, grantResults);

        if (requestCode == CAMERA_PERMISSION_REQUEST) {

            if (pendingRequest != null) {

                if (grantResults.length > 0 &&
                        grantResults[0] ==
                        PackageManager.PERMISSION_GRANTED) {

                    pendingRequest.grant(new String[]{
                            PermissionRequest.RESOURCE_VIDEO_CAPTURE
                    });

                } else {
                    pendingRequest.deny();
                }

                pendingRequest = null;
            }
        }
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

        if (pendingRequest != null) {
            pendingRequest.deny();
            pendingRequest = null;
        }

        if (webView != null) {
            webView.destroy();
            webView = null;
        }

        super.onDestroy();
    }
}
