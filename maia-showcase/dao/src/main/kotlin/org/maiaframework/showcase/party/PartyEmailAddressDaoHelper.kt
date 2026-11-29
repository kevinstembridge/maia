package org.maiaframework.showcase.party

import java.util.UUID
import org.maiaframework.domain.contact.EmailAddress
import org.maiaframework.domain.contact.EmailAddressPurpose
import org.maiaframework.showcase.contact.EmailAddressDao
import org.maiaframework.showcase.contact.EmailAddressEntity
import org.maiaframework.showcase.party.contact.PartyEmailAddressDao
import org.maiaframework.showcase.party.contact.PartyEmailAddressEntity
import org.maiaframework.showcase.party.contact.PartyEmailAddressEntityFilters
import org.springframework.stereotype.Component


@Component
class PartyEmailAddressDaoHelper(
    private val partyEmailAddressDao: PartyEmailAddressDao,
    private val emailAddressDao: EmailAddressDao
) {


    fun findLoginEmailAddress(emailAddressEntity: EmailAddressEntity): PartyEmailAddressEntity {

        val found = findBy(emailAddressEntity)

        if (found.size > 1) {
            throw RuntimeException("Only expecting to find one login email address for ${emailAddressEntity.emailAddress} but found $found")
        }

        return found.first()

    }


    fun findOneOrNullLoginEmailAddress(emailAddressEntity: EmailAddressEntity): PartyEmailAddressEntity? {

        val found = findBy(emailAddressEntity)

        return found.firstOrNull()

    }


    private fun findBy(emailAddressEntity: EmailAddressEntity): List<PartyEmailAddressEntity> {

        val filters = PartyEmailAddressEntityFilters()

        val filter = filters.and(
            filters.emailAddress eq emailAddressEntity.emailAddress,
            filters.purposes contains EmailAddressPurpose.USER_LOGIN,
            filters.isEffectiveNow(),
        )

        return partyEmailAddressDao.findAllBy(filter)

    }


    fun findFirstEffectiveLoginEmailAddressForParty(partyId: UUID): EmailAddressEntity? {

        return findEffectiveLoginEmailAddressesByParty(partyId)
            .firstOrNull()
            ?.let {
                this.emailAddressDao.findByPrimaryKeyOrNull(it.emailAddress)
            }

    }


    private fun findEffectiveLoginEmailAddressesByParty(partyId: UUID): List<PartyEmailAddressEntity> {

        val filters = PartyEmailAddressEntityFilters()

        val filter = filters.and(
            filters.party eq partyId,
            filters.purposes contains EmailAddressPurpose.USER_LOGIN,
            filters.isEffectiveNow(),
        )

        return partyEmailAddressDao.findAllBy(filter)

    }


    fun findPrimaryEmailAddress(partyId: UUID): EmailAddress? {

        val filters = PartyEmailAddressEntityFilters()

        val filter = filters.and(
            filters.party eq partyId,
            filters.isPrimaryContact eq true,
            filters.isEffectiveNow(),
        )

        val partyEmailAddressEntity = this.partyEmailAddressDao.findAllBy(filter).firstOrNull()

        return partyEmailAddressEntity?.let {
            this.emailAddressDao.findByPrimaryKeyOrNull(it.emailAddress)?.emailAddress
        }

    }


}
