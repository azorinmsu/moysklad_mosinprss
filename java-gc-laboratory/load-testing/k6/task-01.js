import { buildOptions, hit } from './lib.js';
export const options = buildOptions({ smoke: 2, development: 10, full: 30, soak: 5 });
export default function () {
  hit('/api/products/1');
}
