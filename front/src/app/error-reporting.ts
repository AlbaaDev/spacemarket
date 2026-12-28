import * as Sentry from '@sentry/angular';

/**
 * Production only: sends browser errors to Sentry. As in spotlight.ts, everything goes through
 * console.error, where Angular's default error handler and this app's failed requests both end.
 *
 * A CRM holds other people's data, and the SDK collects a lot by default: everything that could
 * carry a contact's details is switched off here.
 */
export function startErrorReporting(dsn: string) {
  Sentry.init({
    dsn,
    environment: 'prod',
    dataCollection: {
      userInfo: false,
      cookies: false,
      httpHeaders: false,
      httpBodies: [],
      urlQueryParams: false,
      stackFrameVariables: false,
    },
    integrations: [Sentry.captureConsoleIntegration({ levels: ['error'] })],
    // The objects passed to console.error (a server response, a contact) end up in "extra".
    beforeSend: (event) => ({
      ...event,
      extra: undefined,
      request: event.request && { ...event.request, url: withoutQuery(event.request.url) },
    }),
    beforeBreadcrumb: (breadcrumb) => {
      if (breadcrumb.category === 'console') {
        return null;
      }
      const { data } = breadcrumb;
      for (const key of ['url', 'from', 'to']) {
        if (data && typeof data[key] === 'string') {
          data[key] = withoutQuery(data[key]);
        }
      }
      return breadcrumb;
    },
  });
}

/** Query parameters can carry a name or an email being searched for. */
function withoutQuery<T extends string | undefined>(url: T) {
  return url?.split('?')[0];
}
