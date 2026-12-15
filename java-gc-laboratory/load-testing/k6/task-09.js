import { buildOptions, hit } from './lib.js';
export const options = buildOptions({ smoke: 2, development: 5, full: 10, soak: 2 });
export default function () {
  hit('/api/health/live');
}
