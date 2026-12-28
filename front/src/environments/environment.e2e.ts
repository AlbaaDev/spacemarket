/** End-to-end tests (npm run e2e): the dev server forwards /api to the test backend, see proxy.e2e.json. */
export const environment = {
    production: true,
    baseUrl: '/api',
    registrationOpen: true,
    sentryDsn: '',
}
