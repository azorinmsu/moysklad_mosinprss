import { buildOptions, hit } from './lib.js';
export const options = buildOptions({ smoke: 5, development: 20, full: 80, soak: 20 });
export default function () {
  hit('/api/products/3');
}
