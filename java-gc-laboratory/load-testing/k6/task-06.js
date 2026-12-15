import { buildOptions, hit } from './lib.js';
export const options = buildOptions({ smoke: 1, development: 5, full: 10, soak: 2 });
export default function () {
  hit('/api/tasks/06/categories?depth=200&mode=recursive');
}
