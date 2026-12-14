package com.car.lite;

import android.bluetooth.BluetoothProfile;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.media.AudioManager;
import android.os.Handler;
import android.os.Looper;
import android.view.KeyEvent;

public class BtConnectReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(final Context context, Intent intent) {
        if (intent == null) return;
        int state = intent.getIntExtra(BluetoothProfile.EXTRA_STATE, -1);
        if (state == BluetoothProfile.STATE_CONNECTED) {
            // Switch Jancar MCU audio source to Bluetooth by opening BTMusicActivity
            try {
                Intent btMusic = new Intent(Intent.ACTION_MAIN);
                btMusic.addCategory(Intent.CATEGORY_LAUNCHER);
                btMusic.setComponent(new ComponentName("com.jancar.music", "com.jancar.music.activity.BTMusicActivity"));
                btMusic.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                context.startActivity(btMusic);
            } catch (Exception ignored) {
            }

            // Send AVRCP Play after MCU switches channel
            new Handler(Looper.getMainLooper()).postDelayed(() -> {
                try {
                    AudioManager am = (AudioManager) context.getSystemService(Context.AUDIO_SERVICE);
                    if (am != null) {
                        am.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_MEDIA_PLAY));
                        am.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_MEDIA_PLAY));
                    }
                } catch (Exception ignored) {
                }
            }, 1500);
        }
    }
}
