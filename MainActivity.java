package id.smpn1kasiman.spensaka;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.ContentValues;
import android.content.ClipData;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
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
    private Uri pendingCameraUri;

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

                    // Selesaikan callback lama agar WebView tidak terkunci.
                    if (pendingFileCallback != null) {
                        pendingFileCallback.onReceiveValue(null);
                    }
                    pendingFileCallback = filePathCallback;
                    pendingCameraUri = null;

                    // BUKA File Manager secara langsung. Jangan gunakan ACTION_CHOOSER
                    // atau EXTRA_INITIAL_INTENTS karena pada sebagian HP chooser justru
                    // hanya menampilkan kamera dan menyembunyikan pemilih dokumen.
                    Intent documentIntent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                    documentIntent.addCategory(Intent.CATEGORY_OPENABLE);
                    documentIntent.setType("*/*");
                    documentIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    documentIntent.addFlags(Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
                    if (fileChooserParams != null
                            && fileChooserParams.getMode() == FileChooserParams.MODE_OPEN_MULTIPLE) {
                        documentIntent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
                    }

                    try {
                        // Jalankan File Manager langsung, tanpa layar pemilih kamera.
                        startActivityForResult(documentIntent, FILE_CHOOSER_REQUEST_CODE);
                        return true;
                    } catch (ActivityNotFoundException | SecurityException e) {
                        // Fallback ke pemilih konten Android jika DocumentsUI tidak tersedia.
                        try {
                            Intent fallback = new Intent(Intent.ACTION_GET_CONTENT);
                            fallback.addCategory(Intent.CATEGORY_OPENABLE);
                            fallback.setType("*/*");
                            if (fileChooserParams != null
                                    && fileChooserParams.getMode() == FileChooserParams.MODE_OPEN_MULTIPLE) {
                                fallback.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
                            }
                            fallback.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                            startActivityForResult(fallback, FILE_CHOOSER_REQUEST_CODE);
                            return true;
                        } catch (ActivityNotFoundException | SecurityException ex) {
                            // Kamera dipertahankan sebagai jalan terakhir bila pemilih file
                            // Android benar-benar tidak tersedia pada perangkat.
                            Intent cameraIntent = createCameraIntent();
                            if (cameraIntent != null) {
                                try {
                                    startActivityForResult(cameraIntent, FILE_CHOOSER_REQUEST_CODE);
                                    return true;
                                } catch (ActivityNotFoundException | SecurityException cameraError) {
                                    clearPendingFileRequest();
                                    return true;
                                }
                            }
                            clearPendingFileRequest();
                            return true;
                        }
                    }
                }
            });
        } else {
            // Varian Siswa tidak diubah.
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

    private boolean shouldOfferCamera(FileChooserParams params) {
        if (params.isCaptureEnabled()) return true;
        String[] types = params.getAcceptTypes();
        if (types == null || types.length == 0) return false;
        for (String type : types) {
            if (type != null && (type.startsWith("image/") || "image/*".equals(type))) {
                return true;
            }
        }
        return false;
    }

    private Intent createCameraIntent() {
        Intent cameraIntent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        if (cameraIntent.resolveActivity(getPackageManager()) == null) return null;

        try {
            ContentValues values = new ContentValues();
            values.put(MediaStore.Images.Media.DISPLAY_NAME,
                    "SPENSAKA_" + System.currentTimeMillis() + ".jpg");
            values.put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg");
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/SPENSAKA");
            }
            pendingCameraUri = getContentResolver().insert(
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);
            if (pendingCameraUri == null) return null;
            cameraIntent.putExtra(MediaStore.EXTRA_OUTPUT, pendingCameraUri);
            cameraIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION
                    | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
            cameraIntent.setClipData(ClipData.newRawUri("SPENSAKA camera output", pendingCameraUri));
            return cameraIntent;
        } catch (RuntimeException e) {
            pendingCameraUri = null;
            return null;
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != FILE_CHOOSER_REQUEST_CODE) return;
        if (pendingFileCallback == null) return;

        Uri[] selectedFiles = null;
        if (resultCode == Activity.RESULT_OK) {
            if (data != null && data.getClipData() != null) {
                int count = data.getClipData().getItemCount();
                selectedFiles = new Uri[count];
                for (int i = 0; i < count; i++) {
                    selectedFiles[i] = data.getClipData().getItemAt(i).getUri();
                }
            } else if (data != null && data.getData() != null) {
                selectedFiles = new Uri[]{data.getData()};
            } else if (pendingCameraUri != null) {
                selectedFiles = new Uri[]{pendingCameraUri};
            }
        }

        // Bila kamera dibatalkan, hapus entri foto kosong yang sempat dibuat.
        if (selectedFiles == null && pendingCameraUri != null) {
            try {
                getContentResolver().delete(pendingCameraUri, null, null);
            } catch (RuntimeException ignored) { }
        }
        pendingFileCallback.onReceiveValue(selectedFiles);
        pendingFileCallback = null;
        pendingCameraUri = null;
    }

    private void clearPendingFileRequest() {
        if (pendingFileCallback != null) {
            pendingFileCallback.onReceiveValue(null);
            pendingFileCallback = null;
        }
        pendingCameraUri = null;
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
        clearPendingFileRequest();
        if (webView != null) webView.destroy();
        super.onDestroy();
    }
}
