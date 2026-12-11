import { buildOptions, hit } from './lib.js';
export const options = buildOptions({ smoke: 2, development: 10, full: 50, soak: 10 });
export default function () {
  hit('/api/tasks/10/orders/1');
}
