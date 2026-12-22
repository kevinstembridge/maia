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


    /**
     * A change, as opposed to a Correction: ends one user's application and starts a new one on a
     * different Contact Mechanism, under [label], or with the same label if that is null. The old mechanism is left as it was for
     * every other application. The application's own links are not moved: the caller links the
     * new application to whoever the old one reached.
     *
     * @return the id of the new Contact Mechanism Application.
     */
    @Transactional
    open fun change(applicationId: UUID, contactMechanismId: UUID, onDate: LocalDate, label: String? = null): UUID {

        val current = applicationRepo.findByPrimaryKey(applicationId)

        require(current.thruDate == null) { "Contact mechanism application $applicationId has ended." }
        require(current.contactMechanism != contactMechanismId) {
            "A change needs a different contact mechanism from $contactMechanismId."
        }

        end(applicationId, onDate)

        return apply(contactMechanismId, label ?: current.label, onDate)

    }


    @Transactional
    open fun relabel(applicationId: UUID, label: String?) {

        applicationRepo.setFields(
            ContactMechanismApplicationEntityUpdater.forPrimaryKey(applicationId) { label(label) }
        )

    }


    /** Ends the use of a Contact Mechanism. An application with a thru date is no longer current. */
    @Transactional
    open fun end(applicationId: UUID, thruDate: LocalDate) {

        applicationRepo.setFields(
            ContactMechanismApplicationEntityUpdater.forPrimaryKey(applicationId) { thruDate(thruDate) }
        )

    }


}
