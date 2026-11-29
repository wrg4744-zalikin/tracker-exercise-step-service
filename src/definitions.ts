export interface StepCounterStatus {
  available: boolean;
  running: boolean;
  steps: number;
  permissionGranted: boolean;
}

export interface TrackerExerciseStepServicePlugin {
  isAvailable(): Promise<{ available: boolean }>;
  requestPermission(): Promise<{ granted: boolean }>;
  start(options?: { notificationTitle?: string; notificationText?: string }): Promise<{ started: boolean }>;
  stop(): Promise<{ stopped: boolean }>;
  getStatus(): Promise<StepCounterStatus>;
  addListener(
    eventName: 'stepsChanged',
    listenerFunc: (data: { steps: number; timestamp: number }) => void,
  ): Promise<{ remove: () => Promise<void> }>;
}