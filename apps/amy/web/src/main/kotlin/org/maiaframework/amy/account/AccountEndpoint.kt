package org.maiaframework.amy.account

import org.maiaframework.webapp.domain.auth.MaiaUserDetails
import org.springframework.http.HttpStatus
import org.springframework.http.ProblemDetail
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.bind.annotation.RestControllerAdvice
import java.util.UUID


/**
 * System admin account endpoints. The security configuration admits only AMY_SYSADMIN under /api/amy/admin/, so a
 * project admin or any other signed-in user never reaches these.
 */
@RestController
@RequestMapping("/api/amy/admin/users")
class AccountAdminEndpoint(private val service: AccountService) {


    @PostMapping("/{id}/deactivate")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun deactivate(@PathVariable id: UUID, @AuthenticationPrincipal admin: MaiaUserDetails) {

        this.service.deactivate(id, admin.userId)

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


    private fun problem(status: HttpStatus, title: String, detail: String?): ProblemDetail {

        return ProblemDetail.forStatusAndDetail(status, detail ?: title).apply { this.title = title }

    }


}
