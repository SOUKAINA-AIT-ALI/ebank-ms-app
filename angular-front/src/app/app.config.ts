import { ApplicationConfig, inject, provideAppInitializer, provideBrowserGlobalErrorListeners } from '@angular/core';
import {provideHttpClient, withInterceptors} from '@angular/common/http';
import { provideRouter } from '@angular/router';

import { routes } from './app.routes';
import {provideMarkdown} from 'ngx-markdown';
import {loadingInterceptorInterceptor} from './interceptors/loading-interceptor-interceptor';
import {authInterceptor} from './interceptors/auth-interceptor';
import {AuthService} from './services/auth';

export const appConfig: ApplicationConfig = {
  providers: [
    provideBrowserGlobalErrorListeners(),
    provideRouter(routes),
    provideHttpClient(withInterceptors([loadingInterceptorInterceptor, authInterceptor])),
    provideAppInitializer(() => inject(AuthService).initialize()),
    provideMarkdown()
  ]
};
