import {inject} from '@angular/core';
import {CanActivateFn, Router} from '@angular/router';
import {CurrentUserStore} from '@app/gen-components/org/maiaframework/amy/current-user-store';


/**
 * Lets any signed-in user through and sends everyone else to the login page. The project pages use this instead of an
 * authority: which projects a user may reach is decided per project by the server.
 */
export const signedInGuard: CanActivateFn = (_route, state) => {

    const currentUserStore = inject(CurrentUserStore);
    const router = inject(Router);

    if (currentUserStore.isLoggedIn()) {
        return true;
    }

    return router.createUrlTree(['/login'], {queryParams: {return_url: state.url}});

};
