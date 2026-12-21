package id.smpn1kasiman.spensaka;

import android.app.Activity;
import android.content.ContentValues;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.Manifest;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.webkit.PermissionRequest;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.Set;

public class MainActivity extends Activity {
    private static final String CBT_URL = "https://cbt-spensaka.pages.dev/";
    private static final int FILE_CHOOSER_REQUEST = 501;
    private static final int WEB_PERMISSION_REQUEST = 502;

    private WebView webView;
    private ValueCallback<Uri[]> filePathCallback;
    private PermissionRequest pendingWebPermission;
    private Uri pendingCameraUri;

    private static final String[] SUPPORTED_MIME_TYPES = new String[] {
        "image/*",
        "application/msword",
        "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
        "application/vnd.ms-excel",
        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
        "application/pdf"
    };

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
        settings.setSupportMultipleWindows(false);
        settings.setAllowFileAccess(true);
        settings.setAllowContentAccess(true);

        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onShowFileChooser(WebView view, ValueCallback<Uri[]> callback,
                    FileChooserParams params) {
                // Selesaikan callback sebelumnya agar tidak menggantung.
                clearFileChooserCallback();

                filePathCallback = callback;
                try {
                    launchDocumentPicker(params);
                    return true;
                } catch (Exception error) {
                    clearFileChooserCallback();
                    return false;
                }
            }

            @Override
            public void onPermissionRequest(PermissionRequest request) {
                runOnUiThread(() -> {
                    String[] resources = request.getResources();
                    boolean needsCamera = false;
                    boolean needsAudio = false;
                    for (String resource : resources) {
                        if (PermissionRequest.RESOURCE_VIDEO_CAPTURE.equals(resource)) needsCamera = true;
                        if (PermissionRequest.RESOURCE_AUDIO_CAPTURE.equals(resource)) needsAudio = true;
                    }

                    boolean cameraOk = !needsCamera ||
                        checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED;
                    boolean audioOk = !needsAudio ||
                        checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED;

                    if (cameraOk && audioOk) {
                        request.grant(resources);
                    } else {
                        pendingWebPermission = request;
                        ArrayList<String> requested = new ArrayList<>();
                        if (needsCamera) requested.add(Manifest.permission.CAMERA);
                        if (needsAudio) requested.add(Manifest.permission.RECORD_AUDIO);
                        requestPermissions(requested.toArray(new String[0]), WEB_PERMISSION_REQUEST);
                    }
                });
            }
        });

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                Uri uri = request.getUrl();
                String scheme = uri.getScheme();
                if ("https".equalsIgnoreCase(scheme) || "http".equalsIgnoreCase(scheme)) {
                    return false;
                }
                try {
                    startActivity(new Intent(Intent.ACTION_VIEW, uri));
                } catch (Exception ignored) {
                    // Skema yang tidak memiliki aplikasi penangan dibiarkan tidak terbuka.
                }
                return true;
            }
        });

        setContentView(webView);
        if (savedInstanceState == null) webView.loadUrl(CBT_URL);
        else webView.restoreState(savedInstanceState);
    }

    private void launchDocumentPicker(FileChooserParams params) {
        Intent documentIntent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        documentIntent.addCategory(Intent.CATEGORY_OPENABLE);
        documentIntent.setType("*/*");

        // Gunakan tipe yang diminta HTML bila tersedia, tetapi selalu izinkan
        // format impor yang dipakai SPENSAKA (gambar, DOC/DOCX, XLS/XLSX, PDF).
        Set<String> mimeTypes = new LinkedHashSet<>();
        if (params != null && params.getAcceptTypes() != null) {
            for (String accept : params.getAcceptTypes()) {
                addMimeTypeForAcceptValue(mimeTypes, accept);
            }
        }
        for (String mime : SUPPORTED_MIME_TYPES) mimeTypes.add(mime);
        documentIntent.putExtra(Intent.EXTRA_MIME_TYPES, mimeTypes.toArray(new String[0]));

        if (params != null && params.getMode() == FileChooserParams.MODE_OPEN_MULTIPLE) {
            documentIntent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
        }

        Intent chooser = Intent.createChooser(documentIntent, "Pilih file dari HP");

        // Untuk input gambar, sertakan opsi kamera. Galeri tetap tersedia melalui
        // ACTION_OPEN_DOCUMENT. Kamera menggunakan MediaStore, tanpa izin storage.
        if (acceptsImages(params)) {
            Intent cameraIntent = createCameraIntent();
            if (cameraIntent != null) {
                chooser.putExtra(Intent.EXTRA_INITIAL_INTENTS, new Intent[] { cameraIntent });
            }
        }
        startActivityForResult(chooser, FILE_CHOOSER_REQUEST);
    }

    private void addMimeTypeForAcceptValue(Set<String> types, String accept) {
        if (accept == null) return;
        String value = accept.trim().toLowerCase();
        if (value.isEmpty()) return;
        if (value.startsWith(".")) {
            if (".jpg".equals(value) || ".jpeg".equals(value) || ".png".equals(value) ||
                    ".gif".equals(value) || ".webp".equals(value) || ".heic".equals(value)) {
                types.add("image/*");
            } else if (".doc".equals(value)) {
                types.add("application/msword");
            } else if (".docx".equals(value)) {
                types.add("application/vnd.openxmlformats-officedocument.wordprocessingml.document");
            } else if (".xls".equals(value)) {
                types.add("application/vnd.ms-excel");
            } else if (".xlsx".equals(value)) {
                types.add("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            } else if (".pdf".equals(value)) {
                types.add("application/pdf");
            }
        } else if (value.contains("/")) {
            types.add(value);
        }
    }

    private boolean acceptsImages(FileChooserParams params) {
        if (params == null) return true;
        String[] accepts = params.getAcceptTypes();
        if (accepts == null || accepts.length == 0) return true;
        for (String accept : accepts) {
            if (accept == null) continue;
            String value = accept.trim().toLowerCase();
            if (value.isEmpty() || "*/*".equals(value) || value.startsWith("image/") ||
                    value.matches("\\.(jpg|jpeg|png|gif|webp|heic)$")) return true;
        }
        return false;
    }

    private Intent createCameraIntent() {
        Intent camera = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        if (camera.resolveActivity(getPackageManager()) == null) return null;
        ContentValues values = new ContentValues();
        values.put(MediaStore.Images.Media.DISPLAY_NAME, "spensaka_" + System.currentTimeMillis() + ".jpg");
        values.put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg");
        pendingCameraUri = getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);
        if (pendingCameraUri == null) return null;
        camera.putExtra(MediaStore.EXTRA_OUTPUT, pendingCameraUri);
        camera.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
        return camera;
    }

    private void clearFileChooserCallback() {
        if (filePathCallback != null) {
            filePathCallback.onReceiveValue(null);
            filePathCallback = null;
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != FILE_CHOOSER_REQUEST) return;

        Uri[] results = null;
        if (resultCode == RESULT_OK) {
            if (data != null && data.getClipData() != null) {
                int count = data.getClipData().getItemCount();
                results = new Uri[count];
                for (int i = 0; i < count; i++) {
                    results[i] = data.getClipData().getItemAt(i).getUri();
                }
            } else if (data != null && data.getData() != null) {
                results = new Uri[] { data.getData() };
            } else if (pendingCameraUri != null) {
                // Kamera biasanya mengembalikan RESULT_OK tanpa data URI karena
                // foto sudah ditulis ke EXTRA_OUTPUT.
                results = new Uri[] { pendingCameraUri };
            }
        }

        if (filePathCallback != null) {
            filePathCallback.onReceiveValue(results);
            filePathCallback = null;
        }
        boolean cameraResultUsed = results != null && results.length == 1 &&
            pendingCameraUri != null && pendingCameraUri.equals(results[0]);
        if (pendingCameraUri != null && !cameraResultUsed) {
            try { getContentResolver().delete(pendingCameraUri, null, null); }
            catch (Exception ignored) {}
        }
        pendingCameraUri = null;
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == WEB_PERMISSION_REQUEST && pendingWebPermission != null) {
            boolean granted = grantResults.length > 0;
            for (int result : grantResults) granted &= result == PackageManager.PERMISSION_GRANTED;
            if (granted) pendingWebPermission.grant(pendingWebPermission.getResources());
            else pendingWebPermission.deny();
            pendingWebPermission = null;
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        if (webView != null) webView.saveState(outState);
    }

    @Override
    public void onBackPressed() {
        if (webView != null && webView.canGoBack()) webView.goBack();
        else super.onBackPressed();
    }

    @Override
    protected void onDestroy() {
        clearFileChooserCallback();
        if (pendingWebPermission != null) {
            pendingWebPermission.deny();
            pendingWebPermission = null;
        }
        if (webView != null) {
            webView.destroy();
            webView = null;
        }
        super.onDestroy();
    }
}
