import http from 'k6/http';
import { check } from 'k6';

const profiles = {
  smoke: { warmup: '10s', measure: '30s' },
  development: { warmup: '30s', measure: '90s' },
  full: { warmup: '2m', measure: '5m' },
  soak: { warmup: '2m', measure: '30m' },
};

export function buildOptions(rates, fullMeasure) {
  const profile = __ENV.PROFILE || 'smoke';
  const selected = profiles[profile] || profiles.smoke;
  const measure = profile === 'full' && fullMeasure ? fullMeasure : selected.measure;
  const rate = rates[profile] || rates.smoke;
  return {
    summaryTrendStats: ['avg', 'med', 'p(50)', 'p(95)', 'p(99)', 'p(99.9)', 'count'],
    thresholds: profile === 'smoke' ? { http_req_failed: ['rate<0.05'] } : {},
    scenarios: {
      warmup: {
        executor: 'constant-arrival-rate',
        rate: Math.max(1, Math.floor(rate / 5)),
        timeUnit: '1s',
        duration: selected.warmup,
        preAllocatedVUs: 5,
        maxVUs: 50,
        tags: { phase: 'warmup' },
      },
      measure: {
        executor: 'constant-arrival-rate',
        rate: rate,
        timeUnit: '1s',
        duration: measure,
        startTime: selected.warmup,
        preAllocatedVUs: 10,
        maxVUs: 200,
        tags: { phase: 'measure' },
      },
    },
  };
}

export function hit(path) {
  const response = http.get(`${__ENV.BASE_URL || 'http://localhost:8080'}${path}`);
  check(response, { 'status is 200': (value) => value.status === 200 });
}
