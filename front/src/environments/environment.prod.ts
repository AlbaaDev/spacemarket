export const environment = {
    production: true,
    // baseUrl : 'http://marketspace.us-east-1.elasticbeanstalk.com'
    baseUrl: 'https://spacemarket-back-hjapg7ekdub5fzeg.canadacentral-01.azurewebsites.net',
    // The backend refuses POST /auth/register in production; the sign-up page and links are hidden too.
    registrationOpen: false,
    // Address of the Sentry project (public by design: it only allows sending errors).
    sentryDsn: 'https://245a4918224611ad73cdf24e528e45d3@o4512680743993344.ingest.de.sentry.io/4512680772829264',
}