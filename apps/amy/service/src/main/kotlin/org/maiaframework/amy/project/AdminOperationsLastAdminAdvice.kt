package org.maiaframework.amy.project

import org.aopalliance.intercept.MethodInterceptor
import org.aopalliance.intercept.MethodInvocation
import org.maiaframework.amy.user.UserGroupMembershipRepo
import org.springframework.aop.Advisor
import org.springframework.aop.support.DefaultPointcutAdvisor
import org.springframework.aop.support.StaticMethodMatcherPointcut
import org.springframework.beans.factory.ObjectProvider
import org.springframework.beans.factory.config.BeanDefinition
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.context.annotation.Role
import org.springframework.transaction.PlatformTransactionManager
import org.springframework.transaction.support.TransactionTemplate
import java.lang.reflect.Method
import java.util.UUID


/**
 * Routes the system admin's generated delete and update operations for groups, memberships and project links through
 * the [LastAdminGuard], without touching generated code: it advises the generated CRUD services from outside.
 *
 * Each advised call runs in a transaction (it joins the service's own), and is rolled back if it would leave a project
 * without an administrator. Creates are not advised: adding a member, link or group never removes administrative reach.
 */
@Configuration(proxyBeanMethods = false)
class AdminOperationsLastAdminAdvice {


    @Bean
    @Role(BeanDefinition.ROLE_INFRASTRUCTURE)
    fun adminOperationsLastAdminAdvisor(
        guard: ObjectProvider<LastAdminGuard>,
        membershipRepo: ObjectProvider<UserGroupMembershipRepo>,
        linkRepo: ObjectProvider<GroupProjectLinkRepo>,
        transactionManager: ObjectProvider<PlatformTransactionManager>
    ): Advisor {

        val pointcut = object : StaticMethodMatcherPointcut() {
            override fun matches(method: Method, targetClass: Class<*>): Boolean {
                return targetClass.simpleName in ADVISED_SERVICES && (method.name == "delete" || method.name.startsWith("update"))
            }
        }

        val advice = MethodInterceptor { invocation -> guarded(invocation, guard.getObject(), membershipRepo.getObject(), linkRepo.getObject(), transactionManager.getObject()) }

        return DefaultPointcutAdvisor(pointcut, advice)

    }


    private fun guarded(
        invocation: MethodInvocation,
        guard: LastAdminGuard,
        membershipRepo: UserGroupMembershipRepo,
        linkRepo: GroupProjectLinkRepo,
        transactionManager: PlatformTransactionManager
    ): Any? {

        val id = idOf(invocation.arguments.firstOrNull()) ?: return invocation.proceed()

        val projects: List<UUID> = when (invocation.getThis()!!.javaClass.name.substringAfterLast('.').substringBefore("\$\$")) {
            "UserGroupCrudService" -> guard.projectsOfGroup(id)
            "UserGroupMembershipCrudService" -> membershipRepo.findByPrimaryKeyOrNull(id)?.let { guard.projectsOfGroup(it.userGroup) } ?: emptyList()
            else -> listOfNotNull(linkRepo.findByPrimaryKeyOrNull(id)?.amyProject)
        }

        return TransactionTemplate(transactionManager).execute { guard.keepingAdministered(projects) { invocation.proceed() } }

    }


    /** The entity id the call is about: a plain id argument, or the `id` of the request DTO. */
    private fun idOf(argument: Any?): UUID? {

        return when (argument) {
            is UUID -> argument
            null -> null
            else -> runCatching { argument.javaClass.getMethod("getId").invoke(argument) as? UUID }.getOrNull()
        }

    }


    companion object {

        private val ADVISED_SERVICES = setOf("UserGroupCrudService", "UserGroupMembershipCrudService", "GroupProjectLinkCrudService")

    }


}
