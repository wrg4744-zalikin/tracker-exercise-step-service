import { registerPlugin } from '@capacitor/core';
import type { TrackerExerciseStepServicePlugin } from './definitions';

const TrackerExerciseStepService = registerPlugin<TrackerExerciseStepServicePlugin>(
  'TrackerExerciseStepService',
);

export * from './definitions';
export { TrackerExerciseStepService };