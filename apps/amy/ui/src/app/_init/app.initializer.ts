import {HttpClient} from '@angular/common/http';
import {Observable, of, switchMap} from 'rxjs';
import {catchError} from 'rxjs/operators';
import {AuthService} from '@app/gen-components/org/maiaframework/amy/auth-service';


/**
 * Fetches the CSRF cookie, then restores the signed-in user (if the browser still has a session) before the first
 * route is activated, so a page reload does not bounce a signed-in user to the login page.
 */
export function appInitializer(authService: AuthService, http: HttpClient): () => Observable<any> {
    return () => http.get('/csrf').pipe(
        switchMap(() => authService.refreshToken()),
        catchError(() => of(null))
    );
}
