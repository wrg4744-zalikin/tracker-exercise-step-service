package com.trackerexercise.steps;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Build;
import android.os.IBinder;

import androidx.core.app.NotificationCompat;

public class TrackerExerciseStepService extends Service implements SensorEventListener {
    public static final String ACTION_START = "com.trackerexercise.steps.START";
    public static final String ACTION_STOP = "com.trackerexercise.steps.STOP";
    public static final String ACTION_STEPS_UPDATED = "com.trackerexercise.steps.STEPS_UPDATED";
    public static final String PREFS = "tracker_exercise_step_service";
    private static final String CHANNEL_ID = "tracker_exercise_step_tracking";
    private static final int NOTIFICATION_ID = 7341;

    private SensorManager sensorManager;
    private Sensor stepSensor;
    private android.content.SharedPreferences prefs;

    @Override
    public void onCreate() {
        super.onCreate();
        prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        sensorManager = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
        if (sensorManager != null) stepSensor = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER);
        createNotificationChannel();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        String action = intent == null ? ACTION_START : intent.getAction();
        if (ACTION_STOP.equals(action)) {
            stopTracking();
            return START_NOT_STICKY;
        }

        String title = intent == null ? "TRACKER EXERCISE is tracking" :
            intent.getStringExtra("notificationTitle");
        String message = intent == null ? "Step counting is active" :
            intent.getStringExtra("notificationText");
        startForeground(NOTIFICATION_ID, buildNotification(title, message));

        if (stepSensor == null || sensorManager == null) {
            prefs.edit().putBoolean("running", false).apply();
            stopSelf();
            return START_NOT_STICKY;
        }

        if (!prefs.getBoolean("running", false)) {
            prefs.edit().putInt("steps", 0).putFloat("baseline", -1f).putBoolean("running", true).apply();
        }
        sensorManager.registerListener(this, stepSensor, SensorManager.SENSOR_DELAY_NORMAL);
        return START_STICKY;
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (event.sensor.getType() != Sensor.TYPE_STEP_COUNTER || event.values.length == 0) return;
        float totalSinceBoot = event.values[0];
        float baseline = prefs.getFloat("baseline", -1f);
        if (baseline < 0 || totalSinceBoot < baseline) {
            baseline = totalSinceBoot;
            prefs.edit().putFloat("baseline", baseline).apply();
        }
        int steps = Math.max(0, Math.round(totalSinceBoot - baseline));
        prefs.edit().putInt("steps", steps).apply();

        Intent update = new Intent(ACTION_STEPS_UPDATED);
        update.setPackage(getPackageName());
        update.putExtra("steps", steps);
        sendBroadcast(update);
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) { }

    private Notification buildNotification(String title, String message) {
        String safeTitle = title == null ? "TRACKER EXERCISE is tracking" : title;
        String safeMessage = message == null ? "Step counting is active" : message;
        return new NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(safeTitle)
            .setContentText(safeMessage)
            .setSmallIcon(android.R.drawable.ic_menu_mylocation)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .build();
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                CHANNEL_ID, "TRACKER EXERCISE tracking", NotificationManager.IMPORTANCE_LOW
            );
            channel.setDescription("Persistent notification while step tracking is active");
            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager != null) manager.createNotificationChannel(channel);
        }
    }

    private void stopTracking() {
        if (sensorManager != null) sensorManager.unregisterListener(this);
        prefs.edit().putBoolean("running", false).apply();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE);
        } else {
            stopForeground(true);
        }
        stopSelf();
    }

    @Override
    public void onDestroy() {
        if (sensorManager != null) sensorManager.unregisterListener(this);
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) { return null; }
}