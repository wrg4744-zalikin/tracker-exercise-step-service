# TRACKER EXERCISE Step Service

Capacitor 8 Android plugin scaffold for hardware step counting from an Android foreground service.

## Status
**Initial source scaffold only.** It has not yet been compiled, published to npm, integrated into Floot, or tested on a physical phone. Background reliability is not verified until device testing passes.

## JavaScript API
```ts
import { TrackerExerciseStepService } from 'tracker-exercise-step-service';
const available = await TrackerExerciseStepService.isAvailable();
const permission = await TrackerExerciseStepService.requestPermission();
await TrackerExerciseStepService.start();
const status = await TrackerExerciseStepService.getStatus();
const listener = await TrackerExerciseStepService.addListener('stepsChanged', event => console.log(event.steps));
await TrackerExerciseStepService.stop();
await listener.remove();
```

## Requirements and limitations
- Android 10+ requires runtime ACTIVITY_RECOGNITION permission.
- Android 14+ health foreground-service rules apply; notification permission may be needed on Android 13+.
- Device must contain TYPE_STEP_COUNTER hardware sensor.
- OEM battery management can still stop services; test on the target phone and allow unrestricted battery use if required.
- This plugin implements step counting only, not GPS. GPS offline recording is separate; online map tiles may not render offline unless cached.

## Build
```bash
npm install
npm run build
```
Source has not yet passed a build or physical-device test.