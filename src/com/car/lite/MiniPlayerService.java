package com.car.lite;

import android.app.Service;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.PixelFormat;
import android.media.AudioManager;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.MediaSessionManager;
import android.media.session.PlaybackState;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.ImageButton;
import android.widget.TextView;

import java.util.List;

public class MiniPlayerService extends Service {

    private WindowManager wm;
    private View overlay;
    private TextView miniTitle;
    private ImageButton miniPlay;
    private Handler handler;

    private final Runnable updater = new Runnable() {
        @Override
        public void run() {
            updateMini();
            handler.postDelayed(this, 1000);
        }
    };

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public void onCreate() {
        super.onCreate();
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        overlay = LayoutInflater.from(this).inflate(R.layout.mini_player, null);
        miniTitle = overlay.findViewById(R.id.mini_title);
        miniPlay = overlay.findViewById(R.id.mini_play);
        handler = new Handler(Looper.getMainLooper());

        final WindowManager.LayoutParams params = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT);
        params.gravity = Gravity.BOTTOM | Gravity.START;
        params.x = 20;
        params.y = 20;

        miniTitle.setOnTouchListener(new View.OnTouchListener() {
            private int startX, startY;
            private float touchX, touchY;

            @Override
            public boolean onTouch(View v, MotionEvent e) {
                switch (e.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        startX = params.x;
                        startY = params.y;
                        touchX = e.getRawX();
                        touchY = e.getRawY();
                        return true;
                    case MotionEvent.ACTION_MOVE:
                        params.x = startX + (int) (e.getRawX() - touchX);
                        params.y = startY - (int) (e.getRawY() - touchY);
                        wm.updateViewLayout(overlay, params);
                        return true;
                }
                return false;
            }
        });

        overlay.findViewById(R.id.mini_prev).setOnClickListener(v -> sendAction(KeyEvent.KEYCODE_MEDIA_PREVIOUS));
        miniPlay.setOnClickListener(v -> sendAction(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE));
        overlay.findViewById(R.id.mini_next).setOnClickListener(v -> sendAction(KeyEvent.KEYCODE_MEDIA_NEXT));
        overlay.findViewById(R.id.mini_close).setOnClickListener(v -> stopSelf());

        wm.addView(overlay, params);
        handler.post(updater);
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        if (handler != null) handler.removeCallbacks(updater);
        if (overlay != null && wm != null) {
            try {
                wm.removeView(overlay);
            } catch (Exception ignored) {
            }
        }
    }

    private MediaController getController() {
        try {
            MediaSessionManager msm = (MediaSessionManager) getSystemService(Context.MEDIA_SESSION_SERVICE);
            if (msm == null) return null;
            List<MediaController> list = msm.getActiveSessions(new ComponentName(this, MediaListenerService.class));
            for (MediaController mc : list) {
                if ("com.android.bluetooth".equals(mc.getPackageName())) return mc;
            }
            if (!list.isEmpty()) return list.get(0);
        } catch (Exception ignored) {
        }
        return null;
    }

    private void updateMini() {
        MediaController mc = getController();
        if (mc == null) {
            miniTitle.setText("BT Audio");
            miniPlay.setImageResource(R.drawable.ic_play);
            return;
        }
        MediaMetadata meta = mc.getMetadata();
        if (meta != null) {
            String t = meta.getString(MediaMetadata.METADATA_KEY_TITLE);
            miniTitle.setText(t != null && !t.isEmpty() ? t : "BT Audio");
        }
        PlaybackState ps = mc.getPlaybackState();
        boolean playing = ps != null && ps.getState() == PlaybackState.STATE_PLAYING;
        miniPlay.setImageResource(playing ? R.drawable.ic_pause : R.drawable.ic_play);
    }

    private void sendAction(int keyCode) {
        MediaController mc = getController();
        if (mc != null) {
            MediaController.TransportControls tc = mc.getTransportControls();
            if (keyCode == KeyEvent.KEYCODE_MEDIA_PREVIOUS) {
                tc.skipToPrevious();
                return;
            } else if (keyCode == KeyEvent.KEYCODE_MEDIA_NEXT) {
                tc.skipToNext();
                return;
            } else if (keyCode == KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE) {
                PlaybackState ps = mc.getPlaybackState();
                if (ps != null && ps.getState() == PlaybackState.STATE_PLAYING) tc.pause();
                else tc.play();
                return;
            }
        }
        AudioManager am = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
        if (am != null) {
            am.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, keyCode));
            am.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, keyCode));
        }
    }
}
