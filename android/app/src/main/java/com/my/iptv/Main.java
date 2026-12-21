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
  volatile boolean rec;
  java.io.File dir() { return getExternalFilesDir("Recordings"); }
  void toast(String s) { runOnUiThread(() -> android.widget.Toast.makeText(this, s, android.widget.Toast.LENGTH_LONG).show()); }
  java.net.HttpURLConnection open(String url) throws java.io.IOException {
    java.net.HttpURLConnection c = (java.net.HttpURLConnection) new java.net.URL(url).openConnection();
    c.setConnectTimeout(15000);
    c.setReadTimeout(20000);
    c.setRequestProperty("User-Agent", "Mozilla/5.0 (QtEmbedded; U; Linux; C) AppleWebKit/533.3 (KHTML, like Gecko) MAG200 stbapp");
    return c;
  }
  @JavascriptInterface
  public String stalker(String url, String mac, String token) {
    try {
      java.net.HttpURLConnection c = open(url);
      c.setRequestProperty("X-User-Agent", "Model: MAG250; Link: WiFi");
      c.setRequestProperty("Cookie", "mac=" + mac + "; stb_lang=en; timezone=Europe/London");
      if (!token.isEmpty()) c.setRequestProperty("Authorization", "Bearer " + token);
      try (java.util.Scanner s = new java.util.Scanner(c.getInputStream(), "UTF-8")) {
        return s.useDelimiter("\\A").hasNext() ? s.next() : "";
      }
    } catch (Exception e) { return ""; }
  }
  @JavascriptInterface
  public void record(String url, String name) {
    if (rec) { toast("Already recording"); return; }
    if (url.contains(".m3u8")) { toast("This stream type cannot be recorded"); return; }
    rec = true;
    new Thread(() -> {
      java.io.File f = new java.io.File(dir(), name.replaceAll("[^A-Za-z0-9 ]", "") + " " + System.currentTimeMillis() + ".ts");
      try (java.io.InputStream in = open(url).getInputStream(); java.io.OutputStream out = new java.io.FileOutputStream(f)) {
        toast("Recording started");
        byte[] b = new byte[65536];
        int n;
        while (rec && dir().getUsableSpace() > 500000000L && (n = in.read(b)) > 0) out.write(b, 0, n);
        toast("Recording saved");
      } catch (Exception e) { toast("Recording failed"); }
      rec = false;
    }).start();
  }
  @JavascriptInterface
  public void stopRecord() { rec = false; }
  @JavascriptInterface
  public String recordings() {
    org.json.JSONArray a = new org.json.JSONArray();
    java.io.File[] files = dir().listFiles();
    if (files != null) for (java.io.File f : files) {
      try { a.put(new org.json.JSONObject().put("name", f.getName()).put("url", android.net.Uri.fromFile(f).toString())); } catch (org.json.JSONException e) {}
    }
    return a.toString();
  }
  @JavascriptInterface
  public void deleteRecordings() {
    java.io.File[] files = dir().listFiles();
    if (files != null) for (java.io.File f : files) f.delete();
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
