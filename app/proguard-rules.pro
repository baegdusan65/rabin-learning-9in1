# 외부 라이브러리가 없어 별도 규칙이 필요 없다.
-keepclassmembers class com.baegdusan.rabinlearning9in1.MainActivity$AndroidSaveBridge {
    @android.webkit.JavascriptInterface <methods>;
}
