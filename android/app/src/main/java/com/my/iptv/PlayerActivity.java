package com.my.iptv;
import android.app.Activity;
import android.os.Bundle;
import android.view.KeyEvent;
import android.widget.Toast;
import androidx.media3.common.*;
import androidx.media3.datasource.DefaultHttpDataSource;
import androidx.media3.exoplayer.*;
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory;
import androidx.media3.ui.PlayerView;
public class PlayerActivity extends Activity {
  ExoPlayer p;
  PlayerView v;
  protected void onCreate(Bundle b) {
    super.onCreate(b);
    v = new PlayerView(this);
    v.setKeepScreenOn(true);
    v.setShowSubtitleButton(true);
    setContentView(v);
    p = new ExoPlayer.Builder(this, new DefaultRenderersFactory(this).setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_ON))
      .setMediaSourceFactory(new DefaultMediaSourceFactory(new androidx.media3.datasource.DefaultDataSource.Factory(this, new DefaultHttpDataSource.Factory().setAllowCrossProtocolRedirects(true)))).build();
    p.addListener(new Player.Listener() {
      public void onPlayerError(PlaybackException e) { Toast.makeText(PlayerActivity.this, "Playback failed: " + e.getErrorCodeName(), Toast.LENGTH_LONG).show(); }
    });
    v.setPlayer(p);
    p.setMediaItem(MediaItem.fromUri(getIntent().getStringExtra("url")));
    p.prepare();
    p.play();
  }
  public boolean dispatchKeyEvent(KeyEvent e) {
    if (e.getKeyCode() != KeyEvent.KEYCODE_BACK && v.dispatchKeyEvent(e)) return true;
    return super.dispatchKeyEvent(e);
  }
  protected void onStop() { super.onStop(); p.release(); finish(); }
}
