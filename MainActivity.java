
package id.smpn1kasiman.spensaka;

import android.app.Activity;
import android.os.Bundle;
import android.Manifest;
import android.content.pm.PackageManager;
import android.webkit.WebChromeClient;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.webkit.WebSettings;
import android.webkit.PermissionRequest;
import android.graphics.Color;

public class MainActivity extends Activity {
    private WebView webView;
    private PermissionRequest pendingRequest;

    private static final int CAMERA_PERMISSION_REQUEST = 100;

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
            @Override
            public void onPermissionRequest(PermissionRequest request) {
                runOnUiThread(() -> {
                    if (webView == null || request == null) {
                        return;
                    }

                    String pageUrl = webView.getUrl();
                    String requestHost = request.getOrigin().getHost();

                    if (pageUrl == null || requestHost == null ||
                            !request.getOrigin().getScheme().equals("https") ||
                            !requestHost.equals(
                                    android.net.Uri.parse(pageUrl).getHost())) {
                        request.deny();
                        return;
                    }

                    boolean videoRequested = false;

                    for (String resource : request.getResources()) {
                        if (PermissionRequest.RESOURCE_VIDEO_CAPTURE.equals(resource)) {
                            videoRequested = true;
                        }
                    }

                    if (!videoRequested) {
                        request.deny();
                        return;
                    }

                    if (checkSelfPermission(Manifest.permission.CAMERA)
                            == PackageManager.PERMISSION_GRANTED) {
                        request.grant(new String[]{
                                PermissionRequest.RESOURCE_VIDEO_CAPTURE
                        });
                    } else {
                        pendingRequest = request;
                        requestPermissions(
                                new String[]{Manifest.permission.CAMERA},
                                CAMERA_PERMISSION_REQUEST
                        );
                    }
                });
            }

            @Override
            public void onPermissionRequestCanceled(PermissionRequest request) {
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

    @Override
    public void onRequestPermissionsResult(
            int requestCode,
            String[] permissions,
            int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);

        if (requestCode == CAMERA_PERMISSION_REQUEST) {
            if (pendingRequest != null) {
                if (grantResults.length > 0 &&
                        grantResults[0] == PackageManager.PERMISSION_GRANTED) {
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
        if (webView != null) {
            webView.destroy();
            webView = null;
        }
        super.onDestroy();
    }
}
