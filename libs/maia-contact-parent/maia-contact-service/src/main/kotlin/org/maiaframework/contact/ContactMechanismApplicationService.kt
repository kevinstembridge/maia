package org.maiaframework.contact

import org.springframework.transaction.annotation.Transactional
import java.time.LocalDate
import java.util.UUID


open class ContactMechanismApplicationService(
    private val applicationRepo: ContactMechanismApplicationRepo,
) {


    /**
     * Records that a Contact Mechanism is in use. The application links the result to whoever
     * uses it, in a table of its own.
     *
     * @return the id of the new Contact Mechanism Application.
     */
    @Transactional
    open fun apply(
        contactMechanismId: UUID,
        label: String? = null,
        fromDate: LocalDate,
        thruDate: LocalDate? = null,
    ): UUID {

        val application = ContactMechanismApplicationEntity.newInstance(contactMechanismId, fromDate, label, thruDate)
        applicationRepo.insert(application)
        return application.id

    }


}
