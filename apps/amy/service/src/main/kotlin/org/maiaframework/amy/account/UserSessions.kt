package org.maiaframework.amy.account

import org.maiaframework.amy.user.UserRepo
import org.maiaframework.amy.user.UserState
import org.springframework.stereotype.Service
import java.time.Clock
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap


/**
 * Decides whether a signed-in browser session may still be used, and ends every session of a user on demand.
 *
 * Two small checks, made on each request that carries a signed-in session (see the session guard filter):
 * - the user must still be ACTIVE (one primary-key lookup), which is what makes deactivation take effect straight away;
 * - the session must not predate the moment the user's sessions were last ended with [endAllSessionsOf] (an in-memory
 *   map, one entry per user at most). Sessions live in memory too, so a restart forgets both together.
 *
 * Authorities stay as they were at sign-in, exactly as slice 3 accepted; this does not reload them.
 */
@Service
class UserSessions(private val userRepo: UserRepo, private val clock: Clock) {


    private val endedAtMillis = ConcurrentHashMap<UUID, Long>()


    /** Every session the user has now stops working on its next request; a sign-in made afterwards works. */
    fun endAllSessionsOf(userId: UUID) {

        this.endedAtMillis[userId] = this.clock.millis()

    }


    /**
     * True when a session created at [sessionCreatedMillis] for [userId] may carry on. A session created at or before
     * the moment the user's sessions were ended counts as ended.
     */
    fun isUsable(userId: UUID, sessionCreatedMillis: Long): Boolean {

        val endedAt = this.endedAtMillis[userId]
        if (endedAt != null && sessionCreatedMillis <= endedAt) return false

        return this.userRepo.findByPrimaryKeyOrNull(userId)?.state == UserState.ACTIVE

    }


}
