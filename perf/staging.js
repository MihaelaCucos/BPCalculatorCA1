import http from 'k6/http';
import { check } from 'k6';

const baseUrl = __ENV.STAGING_URL;

if (!baseUrl) {
  throw new Error('STAGING_URL must be set to the staging site URL');
}

export const options = {
  vus: 3,
  duration: '30s',
  thresholds: {
    http_req_failed: ['rate<0.01'],
    http_req_duration: ['p(95)<1500'],
  },
};

export default function () {
  const home = http.get(`${baseUrl}/`);
  check(home, {
    'home page responds successfully': (response) => response.status === 200,
    'home page contains calculator title': (response) =>
      response.body.includes('BP Category Calculator'),
  });

  const result = http.post(`${baseUrl}/`, {
    systolic: '120',
    diastolic: '79',
  });
  check(result, {
    'calculation responds successfully': (response) => response.status === 200,
    'calculation returns expected category': (response) =>
      response.body.includes('Pre-High Blood Pressure'),
  });
}
