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
import org.videolan.libvlc.util.VLCVideoLayout;
public class Panel extends FrameLayout {
  final Main m;
  boolean on, full, hw;
  String url, type;
  int aspect;
  ExoPlayer exo; PlayerView exoView;
  LibVLC lib; org.videolan.libvlc.MediaPlayer vlc;
  VideoView sys;
  Panel(Main m) { super(m); this.m = m; setBackgroundColor(0xff000000); setKeepScreenOn(true); }
  void fail(String s) { Toast.makeText(m, "Playback failed: " + s + ". Try another player in More.", Toast.LENGTH_LONG).show(); }
  void start(String u, String t, boolean h) {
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
        vlc.setMedia(media);
        media.release();
        vlc.play();
      } else if (t.equals("Android")) {
        sys = new VideoView(m);
        addView(sys, new LayoutParams(-1, -1, 17));
        sys.setOnErrorListener((p, a, b) -> { fail("Android player error " + a); return true; });
        sys.setMediaController(new MediaController(m));
        sys.setVideoURI(Uri.parse(u));
        sys.start();
      } else {
        MediaCodecSelector sel = (mime, secure, tunnel) -> {
          List<androidx.media3.exoplayer.mediacodec.MediaCodecInfo> l = new ArrayList<>(MediaCodecSelector.DEFAULT.getDecoderInfos(mime, secure, tunnel));
          if (!hw) Collections.sort(l, (a, b) -> Boolean.compare(a.hardwareAccelerated, b.hardwareAccelerated));
          return l;
        };
        DefaultRenderersFactory r = new DefaultRenderersFactory(m).setMediaCodecSelector(sel).setEnableDecoderFallback(true)
          .setExtensionRendererMode(h ? DefaultRenderersFactory.EXTENSION_RENDERER_MODE_ON : DefaultRenderersFactory.EXTENSION_RENDERER_MODE_PREFER);
        exo = new ExoPlayer.Builder(m, r).setMediaSourceFactory(new DefaultMediaSourceFactory(new DefaultDataSource.Factory(m, new DefaultHttpDataSource.Factory().setAllowCrossProtocolRedirects(true)))).build();
        exo.addListener(new Player.Listener() {
          public void onPlayerError(PlaybackException e) { fail(e.getErrorCodeName()); }
        });
        exoView = new PlayerView(m);
        exoView.setShowSubtitleButton(true);
        exoView.setPlayer(exo);
        addView(exoView);
        exo.setMediaItem(MediaItem.fromUri(u));
        exo.prepare();
        exo.play();
      }
    } catch (Throwable e) { fail(String.valueOf(e)); }
    Button b = new Button(m);
    b.setText("More");
    b.setOnClickListener(x -> more());
    addView(b, new LayoutParams(-2, -2, android.view.Gravity.END));
    layoutPanel();
  }
  void release() {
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
    pick("More", new String[]{"Full screen", "Aspect ratio", "Audio track", "Change player", "Decoder: " + (hw ? "Hardware" : "Software"), "Close"}, i -> {
      if (i == 0) { full = !full; layoutPanel(); }
      if (i == 1) aspect();
      if (i == 2) audio();
      if (i == 3) { String[] p = {"VLC", "ExoPlayer", "Android"}; pick("Player", p, n -> start(url, p[n], hw)); }
      if (i == 4) start(url, type, !hw);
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
}
