package com.car.lite;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.media.AudioManager;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.MediaSessionManager;
import android.media.session.PlaybackState;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.KeyEvent;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public class MainActivity extends Activity {

    private static final String PREFS = "car_lite_tiles";
    private static final int[] TILE_IDS = {
            R.id.tile_0, R.id.tile_1, R.id.tile_2,
            R.id.tile_3, R.id.tile_4, R.id.tile_5
    };
    private static final String[][] DEFAULT_TILES = {
            {"Android Auto", "com.andrerinas.headunitrevived", ""},
            {"Offline Maps", "net.osmand.plus", ""},
            {"Bluetooth", "com.jancar.bluetooth", ""},
            {"BT Music", "com.jancar.music", "com.jancar.music.activity.BTMusicActivity"},
            {"Audio / EQ", "com.jancar.audiosettings", ""},
            {"Car Settings", "com.jancar.settings", ""}
    };

    private TextView txtTitle;
    private TextView txtArtist;
    private TextView txtElapsed;
    private TextView txtTotal;
    private ProgressBar progressMedia;
    private ImageButton btnPlayPause;
    private Handler handler;

    private final Runnable mediaUpdater = new Runnable() {
        @Override
        public void run() {
            updateNowPlaying();
            handler.postDelayed(this, 1000);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        txtTitle = findViewById(R.id.txt_track_title);
        txtArtist = findViewById(R.id.txt_track_artist);
        txtElapsed = findViewById(R.id.txt_time_elapsed);
        txtTotal = findViewById(R.id.txt_time_total);
        progressMedia = findViewById(R.id.progress_media);
        btnPlayPause = findViewById(R.id.btn_play_pause);
        handler = new Handler(Looper.getMainLooper());

        setupCustomizableTiles();
        warmupGps();

        bindLaunch(R.id.btn_radio, new String[]{"com.jancar.radio"}, "Radio not found");
        bindLaunch(R.id.btn_airplay, new String[]{"io.github.jqssun.airplay"}, "AirPlay app not found");
        bindLaunch(R.id.btn_android_settings, new String[]{"com.android.settings"}, "Android settings not found");
        findViewById(R.id.btn_all_apps).setOnClickListener(v -> showAllAppsDialog(-1));

        findViewById(R.id.btn_maps_music).setOnClickListener(v -> launchMapsWithMiniPlayer());

        findViewById(R.id.btn_prev).setOnClickListener(v -> sendMediaAction(KeyEvent.KEYCODE_MEDIA_PREVIOUS));
        btnPlayPause.setOnClickListener(v -> sendMediaAction(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE));
        findViewById(R.id.btn_next).setOnClickListener(v -> sendMediaAction(KeyEvent.KEYCODE_MEDIA_NEXT));
    }

    private void warmupGps() {
        try {
            final LocationManager lm = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
            if (lm == null || !lm.isProviderEnabled(LocationManager.GPS_PROVIDER)) return;
            lm.sendExtraCommand(LocationManager.GPS_PROVIDER, "force_xtra_injection", null);
            lm.sendExtraCommand(LocationManager.GPS_PROVIDER, "force_time_injection", null);
            final LocationListener listener = new LocationListener() {
                @Override public void onLocationChanged(Location location) {
                    lm.removeUpdates(this);
                }
                @Override public void onStatusChanged(String provider, int status, Bundle extras) {}
                @Override public void onProviderEnabled(String provider) {}
                @Override public void onProviderDisabled(String provider) {}
            };
            lm.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1000L, 0f, listener, Looper.getMainLooper());
            handler.postDelayed(() -> {
                try { lm.removeUpdates(listener); } catch (Exception ignored) {}
            }, 120_000L);
        } catch (Exception ignored) {
        }
    }

    private void launchMapsWithMiniPlayer() {
        if (!Settings.canDrawOverlays(this)) {
            Toast.makeText(this, "Enable overlay permission for Mini Player", Toast.LENGTH_SHORT).show();
            return;
        }
        startService(new Intent(this, MiniPlayerService.class));
        Intent mapIntent = getPackageManager().getLaunchIntentForPackage("net.osmand.plus");
        if (mapIntent != null) {
            mapIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(mapIntent);
        } else {
            Toast.makeText(this, "OsmAnd not found", Toast.LENGTH_SHORT).show();
        }
    }

    private void setupCustomizableTiles() {
        SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        for (int i = 0; i < TILE_IDS.length; i++) {
            final int index = i;
            Button btn = findViewById(TILE_IDS[i]);
            String label = prefs.getString("label_" + i, DEFAULT_TILES[i][0]);
            btn.setText(label);

            btn.setOnClickListener(v -> launchTile(index));
            btn.setOnLongClickListener(v -> {
                showAllAppsDialog(index);
                return true;
            });
        }
    }

    private void launchTile(int index) {
        SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        String pkg = prefs.getString("pkg_" + index, DEFAULT_TILES[index][1]);
        String cls = prefs.getString("cls_" + index, DEFAULT_TILES[index][2]);
        PackageManager pm = getPackageManager();
        try {
            Intent launch;
            if (cls != null && !cls.isEmpty()) {
                launch = new Intent(Intent.ACTION_MAIN);
                launch.addCategory(Intent.CATEGORY_LAUNCHER);
                launch.setComponent(new ComponentName(pkg, cls));
            } else {
                launch = pm.getLaunchIntentForPackage(pkg);
            }
            if (launch != null) {
                launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(launch);
                return;
            }
        } catch (Exception ignored) {
        }
        Toast.makeText(this, "App not found", Toast.LENGTH_SHORT).show();
    }

    @Override
    protected void onResume() {
        super.onResume();
        handler.post(mediaUpdater);
    }

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(mediaUpdater);
    }

    @Override
    public void onBackPressed() {
        // Stay on home screen
    }

    private MediaController getActiveBtController() {
        try {
            MediaSessionManager msm = (MediaSessionManager) getSystemService(Context.MEDIA_SESSION_SERVICE);
            if (msm == null) return null;
            ComponentName listener = new ComponentName(this, MediaListenerService.class);
            List<MediaController> controllers = msm.getActiveSessions(listener);
            for (MediaController mc : controllers) {
                if ("com.android.bluetooth".equals(mc.getPackageName())) {
                    return mc;
                }
            }
            if (!controllers.isEmpty()) return controllers.get(0);
        } catch (Exception ignored) {
        }
        return null;
    }

    private String formatMs(long ms) {
        if (ms <= 0) return "0:00";
        long totalSec = ms / 1000L;
        long min = totalSec / 60L;
        long sec = totalSec % 60L;
        return String.format(Locale.US, "%d:%02d", min, sec);
    }

    private void updateNowPlaying() {
        MediaController mc = getActiveBtController();
        if (mc == null) {
            txtTitle.setText("Not Playing");
            txtArtist.setText("Open BT Music or connect phone");
            btnPlayPause.setImageResource(R.drawable.ic_play);
            txtElapsed.setText("0:00");
            txtTotal.setText("0:00");
            progressMedia.setProgress(0);
            return;
        }
        MediaMetadata meta = mc.getMetadata();
        if (meta != null) {
            String title = meta.getString(MediaMetadata.METADATA_KEY_TITLE);
            String artist = meta.getString(MediaMetadata.METADATA_KEY_ARTIST);
            long duration = meta.getLong(MediaMetadata.METADATA_KEY_DURATION);
            txtTitle.setText(title != null && !title.isEmpty() ? title : "Bluetooth Audio");
            txtArtist.setText(artist != null && !artist.isEmpty() ? artist : "Connected");
            txtTotal.setText(formatMs(duration));

            PlaybackState ps = mc.getPlaybackState();
            if (ps != null && duration > 0) {
                long pos = ps.getPosition();
                txtElapsed.setText(formatMs(pos));
                int pct = (int) Math.min(1000, Math.max(0, (pos * 1000L) / duration));
                progressMedia.setProgress(pct);
            } else {
                txtElapsed.setText("0:00");
                progressMedia.setProgress(0);
            }
        }
        PlaybackState ps = mc.getPlaybackState();
        boolean playing = ps != null && ps.getState() == PlaybackState.STATE_PLAYING;
        btnPlayPause.setImageResource(playing ? R.drawable.ic_pause : R.drawable.ic_play);
    }

    private void sendMediaAction(int keyCode) {
        MediaController mc = getActiveBtController();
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
                if (ps != null && ps.getState() == PlaybackState.STATE_PLAYING) {
                    tc.pause();
                } else {
                    tc.play();
                }
                return;
            }
        }
        AudioManager am = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
        if (am != null) {
            am.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, keyCode));
            am.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, keyCode));
        }
    }

    private void bindLaunch(int viewId, final String[] packages, final String missingMsg) {
        findViewById(viewId).setOnClickListener(v -> {
            PackageManager pm = getPackageManager();
            for (String pkg : packages) {
                Intent launch = pm.getLaunchIntentForPackage(pkg);
                if (launch != null) {
                    launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    startActivity(launch);
                    return;
                }
            }
            Toast.makeText(MainActivity.this, missingMsg, Toast.LENGTH_SHORT).show();
        });
    }

    private void showAllAppsDialog(final int tileIndexToAssign) {
        final PackageManager pm = getPackageManager();
        Intent mainIntent = new Intent(Intent.ACTION_MAIN, null);
        mainIntent.addCategory(Intent.CATEGORY_LAUNCHER);
        final List<ResolveInfo> apps = new ArrayList<>(pm.queryIntentActivities(mainIntent, 0));
        Collections.sort(apps, new ResolveInfo.DisplayNameComparator(pm));

        final String[] names = new String[apps.size()];
        for (int i = 0; i < apps.size(); i++) {
            names[i] = apps.get(i).loadLabel(pm).toString();
        }

        String title = tileIndexToAssign >= 0 ? "Assign App to Tile " + (tileIndexToAssign + 1) : "All Apps";
        new AlertDialog.Builder(this)
                .setTitle(title)
                .setItems(names, (dialog, which) -> {
                    ResolveInfo info = apps.get(which);
                    if (tileIndexToAssign >= 0) {
                        String label = names[which];
                        getSharedPreferences(PREFS, MODE_PRIVATE).edit()
                                .putString("label_" + tileIndexToAssign, label)
                                .putString("pkg_" + tileIndexToAssign, info.activityInfo.packageName)
                                .putString("cls_" + tileIndexToAssign, info.activityInfo.name)
                                .apply();
                        Button btn = findViewById(TILE_IDS[tileIndexToAssign]);
                        btn.setText(label);
                        Toast.makeText(this, "Tile updated to " + label, Toast.LENGTH_SHORT).show();
                    } else {
                        Intent launch = new Intent(Intent.ACTION_MAIN);
                        launch.addCategory(Intent.CATEGORY_LAUNCHER);
                        launch.setComponent(new ComponentName(info.activityInfo.packageName, info.activityInfo.name));
                        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                        startActivity(launch);
                    }
                })
                .setNegativeButton("Close", null)
                .show();
    }
}
