package com.trackerexercise.steps;

import android.Manifest;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.core.content.ContextCompat;

import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.PermissionState;
import com.getcapacitor.annotation.CapacitorPlugin;
import com.getcapacitor.annotation.Permission;
import com.getcapacitor.annotation.PermissionCallback;

@CapacitorPlugin(
    name = "TrackerExerciseStepService",
    permissions = {
        @Permission(strings = { Manifest.permission.ACTIVITY_RECOGNITION }, alias = "activityRecognition")
    }
)
public class TrackerExerciseStepServicePlugin extends Plugin {
    private BroadcastReceiver stepsReceiver;

    @Override
    public void load() {
        super.load();
        stepsReceiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                if (TrackerExerciseStepService.ACTION_STEPS_UPDATED.equals(intent.getAction())) {
                    JSObject data = new JSObject();
                    data.put("steps", intent.getIntExtra("steps", 0));
                    data.put("timestamp", System.currentTimeMillis());
                    notifyListeners("stepsChanged", data);
                }
            }
        };
        IntentFilter filter = new IntentFilter(TrackerExerciseStepService.ACTION_STEPS_UPDATED);
        ContextCompat.registerReceiver(
            getContext(), stepsReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED
        );
    }

    @Override
    protected void handleOnDestroy() {
        if (stepsReceiver != null) {
            try { getContext().unregisterReceiver(stepsReceiver); } catch (Exception ignored) {}
            stepsReceiver = null;
        }
        super.handleOnDestroy();
    }

    @PluginMethod
    public void isAvailable(PluginCall call) {
        android.hardware.SensorManager manager =
            (android.hardware.SensorManager) getContext().getSystemService(Context.SENSOR_SERVICE);
        boolean available = manager != null &&
            manager.getDefaultSensor(android.hardware.Sensor.TYPE_STEP_COUNTER) != null;
        JSObject result = new JSObject();
        result.put("available", available);
        call.resolve(result);
    }

    @PluginMethod
    public void requestPermission(PluginCall call) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            JSObject result = new JSObject();
            result.put("granted", true);
            call.resolve(result);
            return;
        }
        if (getPermissionState("activityRecognition") == PermissionState.GRANTED) {
            JSObject result = new JSObject();
            result.put("granted", true);
            call.resolve(result);
        } else {
            requestPermissionForAlias("activityRecognition", call, "permissionResult");
        }
    }

    @PermissionCallback
    private void permissionResult(PluginCall call) {
        JSObject result = new JSObject();
        result.put("granted", getPermissionState("activityRecognition") == PermissionState.GRANTED);
        call.resolve(result);
    }

    @PluginMethod
    public void start(PluginCall call) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
            getPermissionState("activityRecognition") != PermissionState.GRANTED) {
            requestPermissionForAlias("activityRecognition", call, "startAfterPermission");
            return;
        }
        startService(call);
    }

    @PermissionCallback
    private void startAfterPermission(PluginCall call) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
            getPermissionState("activityRecognition") != PermissionState.GRANTED) {
            call.reject("Activity recognition permission was not granted.");
            return;
        }
        startService(call);
    }

    private void startService(PluginCall call) {
        android.hardware.SensorManager manager =
            (android.hardware.SensorManager) getContext().getSystemService(Context.SENSOR_SERVICE);
        if (manager == null || manager.getDefaultSensor(android.hardware.Sensor.TYPE_STEP_COUNTER) == null) {
            call.reject("This device does not have a step-counter sensor.");
            return;
        }
        Intent intent = new Intent(getContext(), TrackerExerciseStepService.class);
        intent.setAction(TrackerExerciseStepService.ACTION_START);
        intent.putExtra("notificationTitle", call.getString("notificationTitle", "TRACKER EXERCISE is tracking"));
        intent.putExtra("notificationText", call.getString("notificationText", "Step counting is active"));
        try {
            ContextCompat.startForegroundService(getContext(), intent);
            JSObject result = new JSObject();
            result.put("started", true);
            call.resolve(result);
        } catch (Exception ex) {
            call.reject("Unable to start step-counting foreground service: " + ex.getMessage());
        }
    }

    @PluginMethod
    public void stop(PluginCall call) {
        Intent intent = new Intent(getContext(), TrackerExerciseStepService.class);
        intent.setAction(TrackerExerciseStepService.ACTION_STOP);
        getContext().startService(intent);
        JSObject result = new JSObject();
        result.put("stopped", true);
        call.resolve(result);
    }

    @PluginMethod
    public void getStatus(PluginCall call) {
        Context context = getContext();
        android.content.SharedPreferences prefs =
            context.getSharedPreferences(TrackerExerciseStepService.PREFS, Context.MODE_PRIVATE);
        android.hardware.SensorManager manager =
            (android.hardware.SensorManager) context.getSystemService(Context.SENSOR_SERVICE);
        boolean available = manager != null &&
            manager.getDefaultSensor(android.hardware.Sensor.TYPE_STEP_COUNTER) != null;
        JSObject result = new JSObject();
        result.put("available", available);
        result.put("running", prefs.getBoolean("running", false));
        result.put("steps", prefs.getInt("steps", 0));
        boolean granted = Build.VERSION.SDK_INT < Build.VERSION_CODES.Q ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACTIVITY_RECOGNITION) == PackageManager.PERMISSION_GRANTED;
        result.put("permissionGranted", granted);
        call.resolve(result);
    }
}