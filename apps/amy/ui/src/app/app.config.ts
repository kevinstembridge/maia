import {
    ApplicationConfig, inject,
    provideAppInitializer,
    provideBrowserGlobalErrorListeners,
    provideZonelessChangeDetection
} from '@angular/core';
import {MAT_FORM_FIELD_DEFAULT_OPTIONS} from '@angular/material/form-field';
import {provideRouter} from '@angular/router';
import {HttpClient, provideHttpClient, withXhr, withXsrfConfiguration} from '@angular/common/http';

import {routes} from './app.routes';
import {appInitializer} from '@app/_init/app.initializer';
import {AuthService} from '@app/gen-components/org/maiaframework/amy/auth-service';


export const appConfig: ApplicationConfig = {
    providers: [
        provideBrowserGlobalErrorListeners(),
        provideHttpClient(withXhr(), withXsrfConfiguration({})),
        provideZonelessChangeDetection(),
        provideRouter(routes),
        {provide: MAT_FORM_FIELD_DEFAULT_OPTIONS, useValue: {appearance: 'outline'}},
        provideAppInitializer(() => {
            const initializerFn = appInitializer(inject(AuthService), inject(HttpClient));
            return initializerFn();
        }),
    ],
};
