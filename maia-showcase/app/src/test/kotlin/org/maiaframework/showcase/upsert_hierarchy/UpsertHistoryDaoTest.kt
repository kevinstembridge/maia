package org.maiaframework.showcase.upsert_hierarchy

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.maiaframework.domain.ChangeType
import org.maiaframework.showcase.AbstractBlackBoxTest
import org.maiaframework.showcase.lowercased_index.LowercasedIndexEditableDao
import org.maiaframework.showcase.lowercased_index.LowercasedIndexEditableEntity
import org.maiaframework.showcase.lowercased_index.LowercasedIndexEditableHistoryDao
import org.maiaframework.showcase.lowercased_index.LowercasedIndexEditableHistoryEntityPk
import org.maiaframework.testing.domain.Anys.anyString
import org.springframework.beans.factory.annotation.Autowired


class UpsertHistoryDaoTest : AbstractBlackBoxTest() {


    @Autowired
    private lateinit var dao: LowercasedIndexEditableDao


    @Autowired
    private lateinit var historyDao: LowercasedIndexEditableHistoryDao


    @Test
    fun `an upsert records an insert as CREATE and an update as UPDATE`() {

        val key = anyString()
        val first = LowercasedIndexEditableEntity.newInstance(alias = null, key = key, label = "first")

        val inserted = this.dao.upsertByKeyIgnoreCase(first)

        // The stored entity, changed: it carries the stored id.
        this.dao.upsertByKeyIgnoreCase(
            LowercasedIndexEditableEntity(inserted.alias, inserted.createdTimestamp, inserted.id, inserted.key, "second", inserted.version)
        )

        // A new entity clashing with the stored one.
        this.dao.upsertByKeyIgnoreCase(LowercasedIndexEditableEntity.newInstance(alias = null, key = key, label = "third"))

        val changeTypes = (1L..3L).map { this.historyDao.findByPrimaryKey(LowercasedIndexEditableHistoryEntityPk(first.id, it)).changeType }

        assertThat(changeTypes).containsExactly(ChangeType.CREATE, ChangeType.UPDATE, ChangeType.UPDATE)

    }


}
