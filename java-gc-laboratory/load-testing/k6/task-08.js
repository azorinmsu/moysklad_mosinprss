import { buildOptions, hit } from './lib.js';
export const options = buildOptions({ smoke: 2, development: 10, full: 40, soak: 10 });
export default function () {
  hit('/api/products/8');
}
