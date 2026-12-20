package com.baegdusan.rabinlearning9in1;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.media.MediaScannerConnection;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.SystemClock;
import android.provider.MediaStore;
import android.util.Base64;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.webkit.ConsoleMessage;
import android.webkit.DownloadListener;
import android.webkit.JavascriptInterface;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * 라빈이 9종 놀이터 — 삼성 갤럭시 탭 10.1 계열(Android 5.0 / API 21 ~ Android 11+)용 WebView 앱.
 *
 * 외부 라이브러리 없이 android.app.Activity + android.webkit.WebView 만 사용한다.
 * 모든 놀이(9종)와 46개 mp3 오디오는 assets/index.html, assets/audio/ 에 들어 있으며
 * 인터넷 연결 없이 file:///android_asset/index.html 로 동작한다.
 *
 * - 가로/세로 회전(fullSensor)을 지원하고 configChanges 로 WebView 상태(그림·진도)를 유지한다.
 * - 그림 저장: 스케치북의 "그림 저장"은 JS 브리지(AndroidSave.saveImage) 또는
 *   DownloadListener(data: URL)로 들어와 Pictures/라빈이놀이터 에 PNG 로 저장된다.
 * - 뒤로가기: 놀이 화면이면 웹 쪽 KL9BACK()이 홈으로 돌아가고, 홈이면 "한 번 더 누르면 종료" 확인.
 */
public class MainActivity extends Activity {

    private static final String TAG = "RabinLearning";
    private static final String APP_URL = "file:///android_asset/index.html";
    private static final String ALBUM_DIR = "라빈이놀이터";
    private static final int REQ_WRITE_STORAGE = 1001;
    private static final long EXIT_CONFIRM_MS = 2000L;

    private WebView webView;
    private long lastBackPressedAt = 0L;
    private String pendingImageDataUrl = null;

    @SuppressLint({"SetJavaScriptEnabled", "AddJavascriptInterface"})
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        requestWindowFeature(Window.FEATURE_NO_TITLE);

        // 아이 학습 중 화면이 꺼지지 않게 + 상태 표시줄 숨김(가로 1280×800 전체 사용)
        getWindow().addFlags(
                WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
                        | WindowManager.LayoutParams.FLAG_FULLSCREEN);

        webView = new WebView(this);
        webView.setBackgroundColor(Color.parseColor("#FFF6E6"));
        webView.setOverScrollMode(View.OVER_SCROLL_NEVER);
        // 아이가 길게 눌러 글자를 선택하거나 컨텍스트 메뉴를 띄우지 않게
        webView.setLongClickable(false);
        webView.setHapticFeedbackEnabled(false);
        webView.setOnLongClickListener(new View.OnLongClickListener() {
            @Override
            public boolean onLongClick(View v) {
                return true;
            }
        });

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        // 별 스티커·진도(localStorage) 저장
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(true);
        // assets/index.html 에서 상대 경로 audio/*.mp3 를 읽기 위함
        settings.setAllowFileAccess(true);
        settings.setAllowContentAccess(false);
        // 구형 WebView(Android 5~10)에서 file:// 페이지의 로컬 오디오 접근 허용
        settings.setAllowFileAccessFromFileURLs(true);
        settings.setAllowUniversalAccessFromFileURLs(true);
        // 터치 없이도 연속 재생·자동 낭독(audio.play)이 되도록
        settings.setMediaPlaybackRequiresUserGesture(false);
        // 시스템 글자 크기 설정과 무관하게 화면에 맞춘 레이아웃 유지
        settings.setTextZoom(100);
        settings.setUseWideViewPort(true);
        settings.setLoadWithOverviewMode(true);
        settings.setSupportZoom(false);
        settings.setBuiltInZoomControls(false);
        settings.setDisplayZoomControls(false);
        settings.setJavaScriptCanOpenWindowsAutomatically(false);
        settings.setCacheMode(WebSettings.LOAD_DEFAULT);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        }

        // JS confirm/alert 등과 콘솔 로그
        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onConsoleMessage(ConsoleMessage m) {
                Log.d(TAG, m.message() + " (" + m.sourceId() + ":" + m.lineNumber() + ")");
                return true;
            }
        });

        // 로컬 페이지 하나만 표시한다. data: URL(그림 저장)과 로컬 외 이동은 차단한다.
        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                Uri uri = request.getUrl();
                if (uri != null && "file".equals(uri.getScheme())
                        && uri.toString().startsWith("file:///android_asset/")) {
                    return false;
                }
                if (uri != null && "data".equals(uri.getScheme())) {
                    handleDownloadUrl(uri.toString());
                }
                return true;
            }

            @Override
            @SuppressWarnings("deprecation")
            public boolean shouldOverrideUrlLoading(WebView view, String url) {
                if (url != null && url.startsWith("file:///android_asset/")) {
                    return false;
                }
                if (url != null && url.startsWith("data:")) {
                    handleDownloadUrl(url);
                }
                return true;
            }
        });

        // 그림 저장: 스케치북의 <a download href="data:image/png;..."> 를 안드로이드에선 받아서 저장
        webView.setDownloadListener(new DownloadListener() {
            @Override
            public void onDownloadStart(String url, String userAgent, String contentDisposition,
                                        String mimetype, long contentLength) {
                handleDownloadUrl(url);
            }
        });

        // 스케치북 JS 가 직접 호출하는 저장 브리지 (구형 WebView 에서도 확실히 저장)
        webView.addJavascriptInterface(new AndroidSaveBridge(), "AndroidSave");

        setContentView(webView);

        if (savedInstanceState == null) {
            webView.loadUrl(APP_URL);
        } else {
            webView.restoreState(savedInstanceState);
        }
    }

    /** 스케치북 "그림 저장"용 JS 브리지 */
    private class AndroidSaveBridge {
        @JavascriptInterface
        public void saveImage(final String dataUrl) {
            runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    handleImageDataUrl(dataUrl, true);
                }
            });
        }
    }

    private void handleDownloadUrl(String url) {
        if (url == null) return;
        if (url.startsWith("data:image/")) {
            handleImageDataUrl(url, true);
        } else if (url.startsWith("blob:")) {
            // blob URL 은 웹에서 바로 읽을 수 없어 JS 브리지(AndroidSave)로 저장하도록 안내만 한다.
            toast("그림을 저장하지 못했어요. 그림판의 💾 그림 저장 버튼을 눌러 주세요.");
        }
    }

    /** data:image/... URL 을 디코딩한 결과 */
    private static class DecodedImage {
        final byte[] bytes;
        final String fileName;
        DecodedImage(byte[] bytes, String fileName) {
            this.bytes = bytes;
            this.fileName = fileName;
        }
    }

    private DecodedImage decodeImageDataUrl(String dataUrl) {
        if (dataUrl == null || !dataUrl.startsWith("data:image/")) return null;
        try {
            int comma = dataUrl.indexOf(',');
            if (comma < 0) return null;
            String meta = dataUrl.substring(5, comma); // 예: image/png;base64
            boolean isBase64 = meta.endsWith(";base64");
            String mime = meta.split(";")[0];
            String payload = dataUrl.substring(comma + 1);
            byte[] bytes = isBase64
                    ? Base64.decode(payload, Base64.DEFAULT)
                    : Uri.decode(payload).getBytes(StandardCharsets.UTF_8);
            String ext = mime.contains("jpeg") || mime.contains("jpg") ? ".jpg" : ".png";
            String stamp = new SimpleDateFormat("yyyyMMdd-HHmmss", Locale.KOREA).format(new Date());
            return new DecodedImage(bytes, "라빈이-그림-" + stamp + ext);
        } catch (Exception e) {
            Log.w(TAG, "decode failed", e);
            return null;
        }
    }

    private void handleImageDataUrl(String dataUrl, boolean mayRequestPermission) {
        DecodedImage img = decodeImageDataUrl(dataUrl);
        if (img == null) {
            toast("그림을 저장하지 못했어요.");
            return;
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            // Android 10+: MediaStore (권한 불필요) → 갤러리 Pictures/라빈이놀이터
            if (!saveToMediaStore(img.bytes, img.fileName)) {
                saveFallbackToAppDir(img.bytes, img.fileName);
            }
            return;
        }
        // Android 5~9: 외부 저장소 권한이 있으면 Pictures/라빈이놀이터, 없으면 요청
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M
                && checkSelfPermission(android.Manifest.permission.WRITE_EXTERNAL_STORAGE)
                != PackageManager.PERMISSION_GRANTED) {
            if (mayRequestPermission) {
                pendingImageDataUrl = dataUrl;
                requestPermissions(new String[]{android.Manifest.permission.WRITE_EXTERNAL_STORAGE}, REQ_WRITE_STORAGE);
            } else {
                saveFallbackToAppDir(img.bytes, img.fileName);
            }
            return;
        }
        if (!saveToPublicPictures(img.bytes, img.fileName)) {
            saveFallbackToAppDir(img.bytes, img.fileName);
        }
    }

    private boolean saveToMediaStore(byte[] bytes, String fileName) {
        Uri uri = null;
        try {
            ContentResolver resolver = getContentResolver();
            ContentValues values = new ContentValues();
            values.put(MediaStore.Images.Media.DISPLAY_NAME, fileName);
            values.put(MediaStore.Images.Media.MIME_TYPE, "image/png");
            values.put(MediaStore.Images.Media.RELATIVE_PATH,
                    Environment.DIRECTORY_PICTURES + File.separator + ALBUM_DIR);
            values.put(MediaStore.Images.Media.IS_PENDING, 1);
            uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);
            if (uri == null) return false;
            OutputStream os = resolver.openOutputStream(uri);
            if (os == null) return false;
            try {
                os.write(bytes);
                os.flush();
            } finally {
                os.close();
            }
            values.clear();
            values.put(MediaStore.Images.Media.IS_PENDING, 0);
            resolver.update(uri, values, null, null);
            toast("그림을 갤러리에 저장했어요! (Pictures/" + ALBUM_DIR + ")");
            return true;
        } catch (Exception e) {
            Log.w(TAG, "MediaStore save failed", e);
            if (uri != null) {
                try { getContentResolver().delete(uri, null, null); } catch (Exception ignored) { }
            }
            return false;
        }
    }

    @SuppressWarnings("deprecation")
    private boolean saveToPublicPictures(byte[] bytes, String fileName) {
        try {
            File dir = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), ALBUM_DIR);
            if (!dir.exists() && !dir.mkdirs()) return false;
            File out = new File(dir, fileName);
            FileOutputStream fos = new FileOutputStream(out);
            try {
                fos.write(bytes);
                fos.flush();
            } finally {
                fos.close();
            }
            MediaScannerConnection.scanFile(this, new String[]{out.getAbsolutePath()}, new String[]{"image/png"}, null);
            toast("그림을 저장했어요! (Pictures/" + ALBUM_DIR + "/" + fileName + ")");
            return true;
        } catch (Exception e) {
            Log.w(TAG, "public Pictures save failed", e);
            return false;
        }
    }

    /** 권한이 없거나 외부 저장소를 쓸 수 없을 때: 앱 전용 사진 폴더에 저장 (권한 불필요) */
    private void saveFallbackToAppDir(byte[] bytes, String fileName) {
        try {
            File base = getExternalFilesDir(Environment.DIRECTORY_PICTURES);
            if (base == null) base = getFilesDir();
            File dir = new File(base, ALBUM_DIR);
            if (!dir.exists()) dir.mkdirs();
            File out = new File(dir, fileName);
            FileOutputStream fos = new FileOutputStream(out);
            try {
                fos.write(bytes);
                fos.flush();
            } finally {
                fos.close();
            }
            toast("그림을 앱 사진 폴더에 저장했어요!\n" + out.getAbsolutePath());
        } catch (Exception e) {
            Log.w(TAG, "app dir save failed", e);
            toast("그림을 저장하지 못했어요.");
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode != REQ_WRITE_STORAGE) return;
        String pending = pendingImageDataUrl;
        pendingImageDataUrl = null;
        if (pending == null) return;
        if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            handleImageDataUrl(pending, false);
        } else {
            // 권한을 거부해도 앱 전용 폴더에는 저장되게 처리
            DecodedImage img = decodeImageDataUrl(pending);
            if (img != null) saveFallbackToAppDir(img.bytes, img.fileName);
        }
    }

    private void toast(String msg) {
        try {
            Toast.makeText(MainActivity.this, msg, Toast.LENGTH_LONG).show();
        } catch (Exception ignored) { }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        if (webView != null) {
            webView.saveState(outState);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (webView != null) {
            webView.onResume();
            webView.resumeTimers();
        }
    }

    @Override
    protected void onPause() {
        if (webView != null) {
            webView.onPause();
            webView.pauseTimers();
        }
        super.onPause();
    }

    /**
     * 뒤로가기: 놀이 화면 안이면 웹의 KL9BACK() 이 홈으로 돌아간다.
     * 이미 홈이면 2초 안에 한 번 더 눌러야 종료(아이가 실수로 나가지 않게 확인).
     */
    @Override
    public void onBackPressed() {
        if (webView == null) {
            super.onBackPressed();
            return;
        }
        webView.evaluateJavascript("(window.KL9BACK && window.KL9BACK()) ? '1' : '0'", new ValueCallback<String>() {
            @Override
            public void onReceiveValue(String value) {
                boolean wentHome = value != null && value.contains("1");
                if (wentHome) return;
                long now = SystemClock.elapsedRealtime();
                if (now - lastBackPressedAt <= EXIT_CONFIRM_MS) {
                    lastBackPressedAt = 0L;
                    finish();
                } else {
                    lastBackPressedAt = now;
                    toast("한 번 더 누르면 앱을 끝내요");
                }
            }
        });
    }

    @Override
    protected void onDestroy() {
        if (webView != null) {
            if (webView.getParent() instanceof ViewGroup) {
                ((ViewGroup) webView.getParent()).removeView(webView);
            }
            webView.removeJavascriptInterface("AndroidSave");
            webView.setDownloadListener(null);
            webView.destroy();
            webView = null;
        }
        super.onDestroy();
    }
}
