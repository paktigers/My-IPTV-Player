package com.my.iptv;
import android.app.Activity;
import android.os.Bundle;
import android.webkit.*;
public class Main extends Activity {
  WebView w;
  protected void onCreate(Bundle b) {
    super.onCreate(b);
    w = new WebView(this);
    WebSettings s = w.getSettings();
    s.setJavaScriptEnabled(true);
    s.setDomStorageEnabled(true);
    s.setAllowFileAccess(true);
    s.setAllowUniversalAccessFromFileURLs(true);
    s.setMixedContentMode(WebSettings.MIXED_CONTENT_ALWAYS_ALLOW);
    s.setMediaPlaybackRequiresUserGesture(false);
    w.setWebChromeClient(new WebChromeClient());
    w.addJavascriptInterface(this, "Android");
    setContentView(w);
    w.loadUrl("file:///android_asset/index.html");
  }
  @JavascriptInterface
  public void play(String url) {
    startActivity(new android.content.Intent(this, PlayerActivity.class).putExtra("url", url));
  }
  @JavascriptInterface
  public void update(String url) {
    if (!url.startsWith("https://github.com/")) return;
    android.app.DownloadManager dm = (android.app.DownloadManager) getSystemService(DOWNLOAD_SERVICE);
    long id = dm.enqueue(new android.app.DownloadManager.Request(android.net.Uri.parse(url)).setTitle("My IPTV update"));
    runOnUiThread(() -> install(dm, id));
  }
  void install(android.app.DownloadManager dm, long id) {
    android.net.Uri u = dm.getUriForDownloadedFile(id);
    if (u == null) { w.postDelayed(() -> install(dm, id), 2000); return; }
    startActivity(new android.content.Intent(android.content.Intent.ACTION_VIEW)
      .setDataAndType(u, "application/vnd.android.package-archive")
      .addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION));
  }
  public void onBackPressed() {
    w.evaluateJavascript("back()", r -> { if (!"true".equals(r)) finish(); });
  }
}
