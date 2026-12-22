package com.my.iptv;
import android.app.AlertDialog;
import android.net.Uri;
import android.widget.*;
import java.util.*;
import androidx.media3.common.*;
import androidx.media3.datasource.*;
import androidx.media3.exoplayer.*;
import androidx.media3.exoplayer.mediacodec.*;
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory;
import androidx.media3.ui.*;
import org.videolan.libvlc.*;
import org.videolan.libvlc.interfaces.IMedia;
import org.videolan.libvlc.util.VLCVideoLayout;
public class Panel extends FrameLayout {
  final Main m;
  boolean on, full, hw;
  String url, type;
  int aspect;
  String name = "";
  LinearLayout bar;
  SeekBar seek;
  TextView t1, t2, live;
  Button bPlay, bRec;
  boolean seeking;
  long hideAt;
  long lastPos, lastDur;
  final Runnable tick = new Runnable() { public void run() {
    try {
      if (exo != null) { lastPos = exo.getCurrentPosition(); lastDur = exo.getDuration(); }
      else if (vlc != null) { lastPos = vlc.getTime(); lastDur = vlc.getLength(); }
      else if (sys != null) { lastPos = sys.getCurrentPosition(); lastDur = sys.getDuration(); }
    } catch (Throwable e) { }
    if (lastDur < 0) lastDur = 0;
    updateBar();
    postDelayed(this, 1000);
  } };
  long resumeAt() { return lastDur > 120000 ? lastPos : 0; }
  ExoPlayer exo; PlayerView exoView;
  LibVLC lib; org.videolan.libvlc.MediaPlayer vlc;
  VideoView sys;
  Panel(Main m) { super(m); this.m = m; setBackgroundColor(0xff000000); setKeepScreenOn(true); }
  void fail(String s) { Toast.makeText(m, "Playback failed: " + s + ". Try another player in More.", Toast.LENGTH_LONG).show(); }
  void start(String u, String t, boolean h, long ms) {
    release(); url = u; type = t; hw = h; on = true;
    try {
      if (t.equals("VLC")) {
        lib = new LibVLC(m, new ArrayList<>(Arrays.asList("--network-caching=1500", "--http-reconnect")));
        vlc = new org.videolan.libvlc.MediaPlayer(lib);
        VLCVideoLayout v = new VLCVideoLayout(m);
        addView(v);
        vlc.attachViews(v, null, false, false);
        vlc.setEventListener(e -> { if (e.type == org.videolan.libvlc.MediaPlayer.Event.EncounteredError) m.runOnUiThread(() -> fail("VLC error")); });
        Media media = new Media(lib, Uri.parse(u));
        media.setHWDecoderEnabled(h, false);
        if (ms > 0) media.addOption(":start-time=" + ms / 1000);
        vlc.setMedia(media);
        media.release();
        vlc.play();
      } else if (t.equals("Android")) {
        sys = new VideoView(m);
        addView(sys, new LayoutParams(-1, -1, 17));
        sys.setOnErrorListener((p, a, b) -> { fail("Android player error " + a); return true; });
        sys.setMediaController(new MediaController(m));
        sys.setVideoURI(Uri.parse(u));
        if (ms > 0) sys.seekTo((int) ms);
        sys.start();
      } else {
        MediaCodecSelector sel = (mime, secure, tunnel) -> {
          List<androidx.media3.exoplayer.mediacodec.MediaCodecInfo> l = new ArrayList<>(MediaCodecSelector.DEFAULT.getDecoderInfos(mime, secure, tunnel));
          if (!hw) Collections.sort(l, (a, b) -> Boolean.compare(a.hardwareAccelerated, b.hardwareAccelerated));
          return l;
        };
        DefaultRenderersFactory r = new DefaultRenderersFactory(m).setMediaCodecSelector(sel).setEnableDecoderFallback(true)
          .setExtensionRendererMode(h ? DefaultRenderersFactory.EXTENSION_RENDERER_MODE_OFF : DefaultRenderersFactory.EXTENSION_RENDERER_MODE_ON);
        exo = new ExoPlayer.Builder(m, r).setMediaSourceFactory(new DefaultMediaSourceFactory(new DefaultDataSource.Factory(m, new DefaultHttpDataSource.Factory().setAllowCrossProtocolRedirects(true)))).build();
        exo.addListener(new Player.Listener() {
          public void onPlayerError(PlaybackException e) { fail(e.getErrorCodeName()); }
        });
        exoView = new PlayerView(m);
        exoView.setShowSubtitleButton(true);
        exoView.setUseController(false);
        exoView.setPlayer(exo);
        addView(exoView);
        exo.setMediaItem(MediaItem.fromUri(u), Math.max(0, ms));
        exo.prepare();
        exo.play();
      }
    } catch (Throwable e) { fail(String.valueOf(e)); }
    android.widget.ImageButton g = new android.widget.ImageButton(m);
    g.setImageResource(R.drawable.ic_gear);
    android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
    bg.setShape(android.graphics.drawable.GradientDrawable.OVAL);
    bg.setColor(0x99000000);
    g.setBackground(bg);
    g.setContentDescription("Player settings");
    g.setOnClickListener(x -> more());
    int s = (int) (44 * getResources().getDisplayMetrics().density), mg = s / 5;
    LayoutParams lp = new LayoutParams(s, s, android.view.Gravity.END | android.view.Gravity.TOP);
    lp.setMargins(0, mg, mg, 0);
    addView(g, lp);
    lastPos = 0; lastDur = 0;
    buildBar();
    post(tick);
    layoutPanel();
  }
  void release() {
    removeCallbacks(tick);
    if (exo != null) { exo.release(); exo = null; exoView = null; }
    if (vlc != null) { vlc.stop(); vlc.detachViews(); vlc.release(); vlc = null; lib.release(); lib = null; }
    if (sys != null) { sys.stopPlayback(); sys = null; }
    removeAllViews();
  }
  void stop() { release(); on = false; full = false; layoutPanel(); }
  boolean landscape() { return getResources().getConfiguration().orientation == 2; }
  void layoutPanel() {
    boolean big = on && (full || landscape());
    getLayoutParams().height = !on ? 0 : big ? -1 : getResources().getDisplayMetrics().widthPixels * 9 / 16;
    m.w.setVisibility(big ? GONE : VISIBLE);
    requestLayout();
  }
  void pick(String title, String[] items, java.util.function.IntConsumer fn) {
    new AlertDialog.Builder(m).setTitle(title).setItems(items, (d, i) -> fn.accept(i)).show();
  }
  void more() {
    pick("Player settings", new String[]{"Full screen", "Aspect ratio", "Audio track", "Change player", "Decoder: " + (hw ? "Hardware" : "Software"), "Close"}, i -> {
      if (i == 0) { full = !full; layoutPanel(); }
      if (i == 1) aspect();
      if (i == 2) audio();
      if (i == 3) { String[] p = {"VLC", "ExoPlayer", "Android"}; pick("Player", p, n -> start(url, p[n], hw, resumeAt())); }
      if (i == 4) start(url, type, !hw, resumeAt());
      if (i == 5) stop();
    });
  }
  void aspect() {
    aspect = (aspect + 1) % 3;
    if (exoView != null) exoView.setResizeMode(new int[]{AspectRatioFrameLayout.RESIZE_MODE_FIT, AspectRatioFrameLayout.RESIZE_MODE_FILL, AspectRatioFrameLayout.RESIZE_MODE_ZOOM}[aspect]);
    if (vlc != null) vlc.setAspectRatio(new String[]{null, "16:9", "4:3"}[aspect]);
  }
  void audio() {
    if (vlc != null) {
      org.videolan.libvlc.MediaPlayer.TrackDescription[] t = vlc.getAudioTracks();
      if (t == null) return;
      String[] names = new String[t.length];
      for (int n = 0; n < t.length; n++) names[n] = t[n].name;
      pick("Audio track", names, n -> vlc.setAudioTrack(t[n].id));
    } else Toast.makeText(m, exo != null ? "Use the gear button in the player controls" : "Not available in this player", Toast.LENGTH_LONG).show();
  }

  float dp() { return getResources().getDisplayMetrics().density; }
  TextView tv(String t) { TextView x = new TextView(m); x.setText(t); x.setTextColor(0xffffffff); x.setTextSize(12); x.setPadding((int) (6 * dp()), 0, (int) (6 * dp()), 0); return x; }
  Button btn(String t, Runnable r) {
    Button b = new Button(m); b.setText(t); b.setAllCaps(false); b.setTextSize(12);
    b.setOnClickListener(v -> { r.run(); showBar(); });
    bar2.addView(b, new LinearLayout.LayoutParams(0, -2, 1));
    return b;
  }
  LinearLayout bar2;
  String fmt(long s) { return (s >= 3600 ? (s / 3600) + ":" + String.format("%02d", s % 3600 / 60) : String.valueOf(s / 60)) + ":" + String.format("%02d", s % 60); }
  void buildBar() {
    bar = new LinearLayout(m); bar.setOrientation(LinearLayout.VERTICAL); bar.setBackgroundColor(0xcc000000);
    int p = (int) (8 * dp()); bar.setPadding(p, p / 2, p, p / 2); bar.setVisibility(GONE);
    LinearLayout r1 = new LinearLayout(m); r1.setGravity(android.view.Gravity.CENTER_VERTICAL);
    t1 = tv("0:00"); t2 = tv(""); live = tv("\u25CF LIVE"); live.setTextColor(0xffff4d6d);
    seek = new SeekBar(m);
    seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
      public void onProgressChanged(SeekBar s, int v, boolean user) { if (user) t1.setText(fmt(v)); }
      public void onStartTrackingTouch(SeekBar s) { seeking = true; }
      public void onStopTrackingTouch(SeekBar s) { seeking = false; seekTo(s.getProgress() * 1000L); showBar(); }
    });
    r1.addView(t1); r1.addView(seek, new LinearLayout.LayoutParams(0, -2, 1)); r1.addView(live, new LinearLayout.LayoutParams(0, -2, 1)); r1.addView(t2);
    bar2 = new LinearLayout(m);
    bPlay = btn("Pause", () -> togglePlay());
    btn("Quality", () -> quality());
    btn("Info", () -> info());
    bRec = btn("\u25CF Rec", () -> { if (m.rec) m.stopRecord(); else m.record(url, name); });
    bar.addView(r1); bar.addView(bar2);
    addView(bar, new LayoutParams(-1, -2, android.view.Gravity.BOTTOM));
  }
  void showBar() { if (bar == null) return; bar.setVisibility(VISIBLE); hideAt = android.os.SystemClock.uptimeMillis() + 5000; updateBar(); bPlay.requestFocus(); }
  void updateBar() {
    if (bar == null || bar.getVisibility() != VISIBLE) return;
    if (!seeking && android.os.SystemClock.uptimeMillis() > hideAt) { bar.setVisibility(GONE); return; }
    boolean vod = lastDur > 120000;
    seek.setVisibility(vod ? VISIBLE : GONE); t1.setVisibility(vod ? VISIBLE : GONE); t2.setVisibility(vod ? VISIBLE : GONE);
    live.setVisibility(vod ? GONE : VISIBLE); bRec.setVisibility(vod ? GONE : VISIBLE);
    if (vod && !seeking) { seek.setMax((int) (lastDur / 1000)); seek.setProgress((int) (lastPos / 1000)); t1.setText(fmt(lastPos / 1000)); t2.setText(fmt(lastDur / 1000)); }
    bRec.setText(m.rec ? "\u25A0 Stop rec" : "\u25CF Rec");
    bPlay.setText(playing() ? "Pause" : "Play");
  }
  public boolean onInterceptTouchEvent(android.view.MotionEvent e) {
    if (e.getAction() == android.view.MotionEvent.ACTION_UP && on && bar != null) {
      boolean inBar = bar.getVisibility() == VISIBLE && e.getY() >= bar.getTop();
      boolean inGear = e.getY() < 60 * dp() && e.getX() > getWidth() - 60 * dp();
      if (!inBar && !inGear) { if (bar.getVisibility() == VISIBLE) bar.setVisibility(GONE); else showBar(); }
    }
    return false;
  }
  boolean playing() { return exo != null ? exo.getPlayWhenReady() : vlc != null ? vlc.isPlaying() : sys != null && sys.isPlaying(); }
  void togglePlay() {
    boolean p = playing();
    if (exo != null) exo.setPlayWhenReady(!p);
    else if (vlc != null) { if (p) vlc.pause(); else vlc.play(); }
    else if (sys != null) { if (p) sys.pause(); else sys.start(); }
  }
  void seekTo(long ms) {
    if (exo != null) exo.seekTo(ms); else if (vlc != null) vlc.setTime(ms); else if (sys != null) sys.seekTo((int) ms);
  }
  void quality() {
    if (exo != null) {
      List<String> names = new ArrayList<>(); List<TrackSelectionOverride> ov = new ArrayList<>();
      names.add("Auto"); ov.add(null);
      for (Tracks.Group g : exo.getCurrentTracks().getGroups()) if (g.getType() == C.TRACK_TYPE_VIDEO)
        for (int j = 0; j < g.length; j++) if (g.isTrackSupported(j)) {
          Format f = g.getTrackFormat(j);
          names.add(f.height + "p  " + f.bitrate / 1000 + " kbps"); ov.add(new TrackSelectionOverride(g.getMediaTrackGroup(), j));
        }
      pick("Quality", names.toArray(new String[0]), n -> {
        TrackSelectionParameters.Builder b = exo.getTrackSelectionParameters().buildUpon().clearOverridesOfType(C.TRACK_TYPE_VIDEO);
        if (ov.get(n) != null) b.addOverride(ov.get(n));
        exo.setTrackSelectionParameters(b.build());
      });
    } else if (vlc != null) {
      org.videolan.libvlc.MediaPlayer.TrackDescription[] t = vlc.getVideoTracks();
      if (t == null || t.length < 2) { Toast.makeText(m, "This stream has only one quality", Toast.LENGTH_SHORT).show(); return; }
      String[] names = new String[t.length];
      for (int n = 0; n < t.length; n++) names[n] = t[n].name;
      pick("Quality", names, n -> vlc.setVideoTrack(t[n].id));
    } else Toast.makeText(m, "Not available in this player", Toast.LENGTH_SHORT).show();
  }
  void info() {
    StringBuilder s = new StringBuilder("Player: " + type + (hw ? " (hardware)" : " (software)") + "\nServer: " + Uri.parse(url).getHost() + "\n");
    if (exo != null) {
      Format v = exo.getVideoFormat(), a = exo.getAudioFormat();
      if (v != null) s.append("Video: ").append(v.width).append("x").append(v.height).append("  ").append(v.sampleMimeType).append("  ").append(v.bitrate / 1000).append(" kbps\n");
      if (a != null) s.append("Audio: ").append(a.sampleMimeType).append("  ").append(a.channelCount).append(" ch\n");
    } else if (vlc != null && vlc.getMedia() != null) {
      IMedia md = vlc.getMedia();
      for (int i = 0; i < md.getTrackCount(); i++) {
        IMedia.Track t = md.getTrack(i);
        if (t.type == IMedia.Track.Type.Video) { IMedia.VideoTrack vt = (IMedia.VideoTrack) t; s.append("Video: ").append(vt.width).append("x").append(vt.height).append("  ").append(t.codec).append("\n"); }
        else if (t.type == IMedia.Track.Type.Audio) s.append("Audio: ").append(t.codec).append("\n");
      }
      md.release();
    }
    new AlertDialog.Builder(m).setTitle("Stream info").setMessage(s.toString()).setPositiveButton("OK", null).show();
  }
}
