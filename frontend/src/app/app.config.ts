import { LOCALE_ID, ApplicationConfig, provideBrowserGlobalErrorListeners } from '@angular/core';
import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { provideRouter, withComponentInputBinding } from '@angular/router';
import { environment } from '../environments/environment';
import { authInterceptor } from './core/auth.interceptor';
import { fakeBackendInterceptor } from './core/mock/fake-backend.interceptor';
import { routes } from './app.routes';

export const appConfig: ApplicationConfig = {
  providers: [
    provideBrowserGlobalErrorListeners(),
    provideRouter(routes, withComponentInputBinding()),
    provideHttpClient(withInterceptors(environment.useMock ? [authInterceptor, fakeBackendInterceptor] : [authInterceptor])),
    { provide: LOCALE_ID, useValue: 'es-PE' },
  ],
};
