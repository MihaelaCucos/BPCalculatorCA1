import http from 'k6/http';
import { check, sleep } from 'k6';

const baseUrl =
  __ENV.BASE_URL ||
  'https://bpcalculatorca1-staging-e9axasbhf9gbfecy.denmarkeast-01.azurewebsites.net';

export const options = {
  stages: [
    { duration: '1m', target: 20 },
    { duration: '1m', target: 20 },
    { duration: '1m', target: 0 },
  ],
  cloud: {
    projectID: 8514436,
    distribution: {
      stockholm: { loadZone: 'amazon:se:stockholm', percent: 100 },
    },
  },
  thresholds: {
    http_req_failed: ['rate<0.01'],
    http_req_duration: ['p(95)<300'],
  },
};

export default function () {
  const response = http.get(`${baseUrl}/`, {
    timeout: '10s',
    tags: { name: 'GET /' },
  });
  check(response, {
    'home page responds successfully': (response) => response.status === 200,
    'home page contains calculator title': (response) =>
      (response.body || '').includes('BP Category Calculator'),
  });

  sleep(3);
}
