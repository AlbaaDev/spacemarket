import { bootstrapApplication } from '@angular/platform-browser';
import { appConfig } from './app/app.config';
import { AppComponent } from './app/app.component';
import { environment } from './environments/environment';

// The Sentry SDK is loaded on demand so it never weighs on the production bundle.
// In production the app starts without waiting for it, and still starts if it can't load.
if (environment.sentryDsn) {
  import('./app/error-reporting')
    .then(m => m.startErrorReporting(environment.sentryDsn))
    .catch(() => undefined);
}

const errorReporting = environment.production
  ? Promise.resolve()
  : import('./app/spotlight').then(m => m.startSpotlight());

errorReporting
  .then(() => bootstrapApplication(AppComponent, appConfig))
  .catch((err) => console.error(err));
