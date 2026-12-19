package com.example.carlauncher;

import android.Manifest;
import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.MediaSessionManager;
import android.media.session.PlaybackState;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import java.util.List;
import java.util.Locale;

public class MainActivity extends Activity {
    private static final int REQ_LOCATION = 41;

    private TextView speedText, batteryText, songText, sourceText;
    private LocationManager locationManager;
    private MediaSessionManager mediaManager;
    private MediaController mediaController;
    private boolean batteryRegistered = false;

    private final BroadcastReceiver batteryReceiver = new BroadcastReceiver() {
        @Override public void onReceive(Context context, Intent intent) {
            int level = intent.getIntExtra("level", 0);
            int status = intent.getIntExtra("status", -1);
            boolean charging = status == 2 || status == 5;
            batteryText.setText(level + "%" + (charging ? "  ⚡" : ""));
        }
    };

    private final LocationListener locationListener = new LocationListener() {
        @Override public void onLocationChanged(Location location) {
            if (!location.hasSpeed()) {
                speedText.setText("--");
                return;
            }
            if (location.hasAccuracy() && location.getAccuracy() > 50f) {
                speedText.setText("--");
                return;
            }
            float kmh = location.getSpeed() * 3.6f;
            speedText.setText(String.format(Locale.getDefault(), "%.0f", kmh));
        }
        @Override public void onProviderDisabled(String provider) {
            speedText.setText("--");
        }
        @Override public void onProviderEnabled(String provider) { }
        @Override public void onStatusChanged(String provider, int status, Bundle extras) { }
    };

    private final MediaController.Callback mediaCallback = new MediaController.Callback() {
        @Override public void onMetadataChanged(MediaMetadata metadata) {
            updateMetadata(metadata);
        }
        @Override public void onPlaybackStateChanged(PlaybackState state) {
            updatePlayButton(state);
        }
    };

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_FULLSCREEN
                | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
        setContentView(R.layout.activity_main);

        speedText = findViewById(R.id.txtSpeed);
        batteryText = findViewById(R.id.txtBattery);
        songText = findViewById(R.id.txtSong);
        sourceText = findViewById(R.id.txtSource);

        mediaManager = (MediaSessionManager) getSystemService(MEDIA_SESSION_SERVICE);
        setupButtons();
    }

    private void setupButtons() {
        findViewById(R.id.btnHome).setOnClickListener(v -> {
            Toast.makeText(this, "Car Launcher ana ekranı", Toast.LENGTH_SHORT).show();
        });
        findViewById(R.id.btnNavigation).setOnClickListener(v -> launchFirst(
                "com.google.android.apps.maps", "ru.yandex.yandexmaps"));
        findViewById(R.id.btnMaps).setOnClickListener(v -> launchFirst(
                "com.google.android.apps.maps"));
        findViewById(R.id.btnYandex).setOnClickListener(v -> launchFirst(
                "ru.yandex.yandexmaps"));
        findViewById(R.id.btnSpotify).setOnClickListener(v -> launchFirst(
                "com.spotify.music"));
        findViewById(R.id.btnPhone).setOnClickListener(v ->
                startActivity(new Intent(Intent.ACTION_DIAL)));
        findViewById(R.id.btnSettings).setOnClickListener(v ->
                startActivity(new Intent(Settings.ACTION_SETTINGS)));
        findViewById(R.id.btnMediaSettings).setOnClickListener(v ->
                startActivity(new Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS")));

        findViewById(R.id.btnPrevious).setOnClickListener(v -> {
            if (mediaController != null) mediaController.getTransportControls().skipToPrevious();
            else refreshMedia();
        });
        findViewById(R.id.btnPlay).setOnClickListener(v -> {
            if (mediaController == null) {
                refreshMedia();
                return;
            }
            PlaybackState s = mediaController.getPlaybackState();
            if (s != null && s.getState() == PlaybackState.STATE_PLAYING)
                mediaController.getTransportControls().pause();
            else
                mediaController.getTransportControls().play();
        });
        findViewById(R.id.btnNext).setOnClickListener(v -> {
            if (mediaController != null) mediaController.getTransportControls().skipToNext();
            else refreshMedia();
        });
    }

    private void launchFirst(String... packages) {
        for (String packageName : packages) {
            Intent intent = getPackageManager().getLaunchIntentForPackage(packageName);
            if (intent != null) {
                startActivity(intent);
                return;
            }
        }
        Toast.makeText(this, "Bu uygulama cihazda yüklü değil.", Toast.LENGTH_SHORT).show();
    }

    private void startGps() {
        if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION}, REQ_LOCATION);
            return;
        }
        try {
            if (locationManager == null)
                locationManager = (LocationManager) getSystemService(LOCATION_SERVICE);
            if (locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                locationManager.requestLocationUpdates(
                        LocationManager.GPS_PROVIDER, 1000L, 1f, locationListener);
            } else {
                speedText.setText("--");
            }
        } catch (SecurityException e) {
            speedText.setText("--");
        }
    }

    private void refreshMedia() {
        if (mediaManager == null) return;
        try {
            List<MediaController> sessions = mediaManager.getActiveSessions(
                    new ComponentName(this, MediaListenerService.class));
            MediaController selected = sessions.isEmpty() ? null : sessions.get(0);

            if (mediaController != null) {
                mediaController.unregisterCallback(mediaCallback);
            }
            mediaController = selected;

            if (mediaController == null) {
                songText.setText("Telefonda müzik başlatın");
                sourceText.setText("Bluetooth sesi araç ünitesinden gelir");
                updatePlayButton(null);
                return;
            }

            mediaController.registerCallback(mediaCallback);
            updateMetadata(mediaController.getMetadata());
            updatePlayButton(mediaController.getPlaybackState());
            CharSequence name = mediaController.getPackageName();
            sourceText.setText(name == null ? "Medya oturumu bağlı" : name);
        } catch (SecurityException e) {
            songText.setText("Medya izni gerekli");
            sourceText.setText("Bildirim erişimini etkinleştirin");
        }
    }

    private void updateMetadata(MediaMetadata metadata) {
        if (metadata == null) {
            songText.setText("Medya bilgisi bekleniyor");
            return;
        }
        String title = metadata.getString(MediaMetadata.METADATA_KEY_TITLE);
        String artist = metadata.getString(MediaMetadata.METADATA_KEY_ARTIST);
        String line = title == null ? "Bilinmeyen parça" : title;
        if (artist != null && !artist.isEmpty()) line += "\n" + artist;
        songText.setText(line);
    }

    private void updatePlayButton(PlaybackState state) {
        Button button = findViewById(R.id.btnPlay);
        if (button == null) return;
        button.setText(state != null && state.getState() == PlaybackState.STATE_PLAYING
                ? "Ⅱ" : "▶");
    }

    @Override protected void onResume() {
        super.onResume();
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_FULLSCREEN
                | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                | View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
        if (!batteryRegistered) {
            registerReceiver(batteryReceiver,
                    new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            batteryRegistered = true;
        }
        startGps();
        refreshMedia();
    }

    @Override protected void onPause() {
        if (locationManager != null) locationManager.removeUpdates(locationListener);
        if (batteryRegistered) {
            unregisterReceiver(batteryReceiver);
            batteryRegistered = false;
        }
        if (mediaController != null) {
            mediaController.unregisterCallback(mediaCallback);
            mediaController = null;
        }
        super.onPause();
    }

    @Override public void onRequestPermissionsResult(
            int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_LOCATION && grantResults.length > 0
                && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            startGps();
        }
    }
}
