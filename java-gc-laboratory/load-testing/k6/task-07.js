import { buildOptions, hit } from './lib.js';
export const options = buildOptions({ smoke: 5, development: 30, full: 500, soak: 50 }, '30m');
export default function () {
  hit('/api/tasks/07/products/1?cache=bounded');
}
