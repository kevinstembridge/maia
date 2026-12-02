package org.maiaframework.amy.account

import org.maiaframework.webapp.domain.auth.MaiaUserDetails
import org.springframework.http.HttpStatus
import org.springframework.http.ProblemDetail
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.bind.annotation.RestControllerAdvice
import java.util.UUID


// Fields are nullable because the JSON module turns blank strings into null
data class InviteUserRequest(val name: String? = null, val emailAddress: String? = null)


data class InvitedUser(val id: UUID)


data class ForgotPasswordRequest(val emailAddress: String? = null)


data class ForgotPasswordResponse(val message: String)


data class LinkRequest(val token: String? = null)


data class SetPasswordRequest(val token: String? = null, val password: String? = null)


data class LinkDetailsResponse(val emailAddress: String)


/**
 * System admin account endpoints. The security configuration admits only AMY_SYSADMIN under /api/amy/admin/, so a
 * project admin or any other signed-in user never reaches these. No response ever carries a token or a link.
 */
@RestController
@RequestMapping("/api/amy/admin/users")
class AccountAdminEndpoint(private val service: AccountService) {


    @PostMapping("/invite")
    @ResponseStatus(HttpStatus.CREATED)
    fun invite(@RequestBody request: InviteUserRequest): InvitedUser {

        return InvitedUser(this.service.invite(request.name ?: "", request.emailAddress ?: ""))

    }


    @PostMapping("/{id}/resend-invite")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun resendInvite(@PathVariable id: UUID) {

        this.service.resendInvite(id)

    }


    @PostMapping("/{id}/revoke-invite")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun revokeInvite(@PathVariable id: UUID) {

        this.service.revokeInvite(id)

    }


    @PostMapping("/{id}/send-reset")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun sendReset(@PathVariable id: UUID) {

        this.service.sendReset(id)

    }


    @PostMapping("/{id}/deactivate")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun deactivate(@PathVariable id: UUID, @AuthenticationPrincipal admin: MaiaUserDetails) {

        this.service.deactivate(id, admin.userId)

    }


}


/**
 * The two account endpoints open to anyone who is not signed in. They need the same CSRF token as login. The token is
 * sent in the body, never the address, so it stays out of access logs.
 */
@RestController
@RequestMapping("/api/amy/open/set-password")
class SetPasswordEndpoint(private val service: AccountService) {


    @PostMapping("/check")
    fun check(@RequestBody request: LinkRequest): LinkDetailsResponse {

        return LinkDetailsResponse(this.service.checkLink(request.token ?: "").emailAddress)

    }


    @PostMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun setPassword(@RequestBody request: SetPasswordRequest) {

        this.service.setPassword(request.token ?: "", request.password ?: "")

    }


}


/** The forgotten-password endpoint: open, CSRF-protected, and the same 200 answer for every address. */
@RestController
@RequestMapping("/api/amy/open/forgot-password")
class ForgotPasswordEndpoint(private val service: AccountService) {


    @PostMapping
    fun request(@RequestBody request: ForgotPasswordRequest): ForgotPasswordResponse {

        this.service.requestReset(request.emailAddress ?: "")
        return ForgotPasswordResponse(MESSAGE)

    }


    companion object {
        const val MESSAGE = "If that address has an account, we've sent a link"
    }


}


@RestControllerAdvice
class AccountExceptionHandler {


    @ExceptionHandler(AmyAccountRequestException::class)
    fun onBadRequest(e: AmyAccountRequestException): ProblemDetail = problem(HttpStatus.BAD_REQUEST, "Cannot save", e.message)


    @ExceptionHandler(AmyAccountConflictException::class)
    fun onConflict(e: AmyAccountConflictException): ProblemDetail = problem(HttpStatus.CONFLICT, "Already exists", e.message)


    @ExceptionHandler(AmyAccountNotFoundException::class)
    fun onNotFound(e: AmyAccountNotFoundException): ProblemDetail = problem(HttpStatus.NOT_FOUND, "Not found", e.message)


    @ExceptionHandler(InvalidLinkException::class)
    fun onInvalidLink(e: InvalidLinkException): ProblemDetail = problem(HttpStatus.GONE, "Link not valid", e.message)


    @ExceptionHandler(InviteEmailFailedException::class)
    fun onSendFailed(e: InviteEmailFailedException): ProblemDetail = problem(HttpStatus.BAD_GATEWAY, "Invite email not sent", e.message)


    @ExceptionHandler(ResetEmailFailedException::class)
    fun onResetSendFailed(e: ResetEmailFailedException): ProblemDetail = problem(HttpStatus.BAD_GATEWAY, "Reset email not sent", e.message)


    private fun problem(status: HttpStatus, title: String, detail: String?): ProblemDetail {

        return ProblemDetail.forStatusAndDetail(status, detail ?: title).apply { this.title = title }

    }


}
