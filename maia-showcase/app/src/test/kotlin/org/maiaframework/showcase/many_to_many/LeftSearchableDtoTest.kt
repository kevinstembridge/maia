package org.maiaframework.showcase.many_to_many

import org.maiaframework.json.JsonFacade
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Disabled
import org.junit.jupiter.api.Test
import org.maiaframework.showcase.AbstractBlackBoxTest
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.mock.web.MockCookie
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user
import org.springframework.test.web.servlet.assertj.MvcTestResultAssert
import java.time.Instant
import java.time.temporal.ChronoUnit

class LeftSearchableDtoTest : AbstractBlackBoxTest() {


    @Autowired
    private lateinit var leftManyDao: LeftManyDao


    @Autowired
    private lateinit var rightManyDao: RightManyDao


    @Autowired
    private lateinit var leftToRightComplexDao: LeftToRightComplexDao


    @Autowired
    private lateinit var jsonFacade: JsonFacade


    private val timestamp1 = Instant.now().truncatedTo(ChronoUnit.MILLIS).minusSeconds(24 * 60 * 60)
    private val timestamp2 = Instant.now().truncatedTo(ChronoUnit.MILLIS)
    private val timestamp3 = Instant.now().truncatedTo(ChronoUnit.MILLIS).plusSeconds(24 * 60 * 60)

    private val someInt1 = 1
    private val someInt2 = 2
    private val someInt3 = 3

    private val leftEntity1 = LeftManyEntityTestBuilder(someInt = someInt1, someString = "aSomeLeftValue1", createdTimestamp = timestamp1).build()
    private val leftEntity2 = LeftManyEntityTestBuilder(someInt = someInt2, someString = "bSomeLeftValue1", createdTimestamp = timestamp2).build()
    private val leftEntity3 = LeftManyEntityTestBuilder(someInt = someInt3, someString = "bSomeLeftValue2", createdTimestamp = timestamp3).build()

    private val rightEntity1 = RightManyEntityTestBuilder(someInt = someInt1, someString = "aSomeRightValue1").build()
    private val rightEntity2 = RightManyEntityTestBuilder(someInt = someInt2, someString = "aSomeRightValue2").build()
    private val rightEntity3 = RightManyEntityTestBuilder(someInt = someInt3, someString = "aSomeRightValue3").build()

    private val left1ToRight1 = LeftToRightComplexEntityTestBuilder(leftId = leftEntity1.id, rightId = rightEntity1.id).build()
    private val left1ToRight2 = LeftToRightComplexEntityTestBuilder(leftId = leftEntity1.id, rightId = rightEntity2.id).build()
    private val left2ToRight1 = LeftToRightComplexEntityTestBuilder(leftId = leftEntity2.id, rightId = rightEntity1.id).build()
    private val left2ToRight2 = LeftToRightComplexEntityTestBuilder(leftId = leftEntity2.id, rightId = rightEntity2.id).build()
    private val left2ToRight3 = LeftToRightComplexEntityTestBuilder(leftId = leftEntity2.id, rightId = rightEntity3.id).build()
    private val left3ToRight1 = LeftToRightComplexEntityTestBuilder(leftId = leftEntity3.id, rightId = rightEntity1.id).build()
    private val left3ToRight2 = LeftToRightComplexEntityTestBuilder(leftId = leftEntity3.id, rightId = rightEntity2.id).build()


    @BeforeEach
    fun beforeEach() {

        this.leftToRightComplexDao.deleteAll()
        this.leftManyDao.deleteAll()
        this.rightManyDao.deleteAll()

        this.leftManyDao.bulkInsert(listOf(leftEntity1, leftEntity2, leftEntity3))
        this.rightManyDao.bulkInsert(listOf(rightEntity1, rightEntity2, rightEntity3))

        this.leftToRightComplexDao.bulkInsert(listOf(
            left1ToRight1,
            left1ToRight2,
            left2ToRight1,
            left2ToRight2,
            left2ToRight3,
            left3ToRight1,
            left3ToRight2
        ))

    }


    @Test
    @Disabled
    fun should_return_403_for_unauthorised_user() {

        val requestBody = asJson(mapOf<String, String>())

        assertThat(
            mockMvc.post().uri("/api/left-many/aggrid_datasource")
                .content(requestBody)
                .exchange()
        ).hasStatus(HttpStatus.FORBIDDEN)

    }


    @Test
    fun testFilter_number_lessThan() {

        submitSearch(
            requestBody = """
            {
                "startRow": 0,
                "endRow": 3,
                "filterModel": {
                    "someIntFromLeft": {
                        "filterType": "number",
                        "type": "lessThan",
                        "filter": 2
                    }
                },
                "sortModel": [
                    {
                        "colId": "someStringFromLeft",
                        "sort": "asc"
                    }
                ]
            }
            """.trimIndent()
        )
            .bodyJson()
            .isEqualTo("""
                {
                    "results": [
                        {
                            "createdTimestamp": "${leftEntity1.createdTimestamp}",
                            "id": "${leftEntity1.id}",
                            "rightEntities": [
                                {
                                    "id": "${rightEntity1.id}",
                                    "displayName": "${rightEntity1.someString}",
                                    "shortcode": ${rightEntity1.someInt}
                                },
                                {
                                    "id": "${rightEntity2.id}",
                                    "displayName": "${rightEntity2.someString}",
                                    "shortcode": ${rightEntity2.someInt}
                                }
                            ],
                            "rightSimpleEntities": [],
                            "someIntFromLeft": ${leftEntity1.someInt},
                            "someStringFromLeft": "${leftEntity1.someString}"
                        }
                    ],
                    "totalResultCount": 1,
                    "offset": 0,
                    "limit": 3,
                    "firstResultIndex": 1,
                    "lastResultIndex": 1
                }""".trimIndent())

    }


    private fun submitSearch(
        path: String = "/api/left-many/search",
        requestBody: String,
    ): MvcTestResultAssert {

        return assertThat(
            mockMvc.post().uri(path)
                .contentType(MediaType.APPLICATION_JSON)
                .content(requestBody)
                .characterEncoding("UTF-8")
                .with(user("nigel").roles("ADMIN"))
                .cookie(MockCookie("XSRF-TOKEN", "test-csrf-token"))
                .header("X-XSRF-TOKEN", "test-csrf-token")
                .exchange()
        ).debug()

    }


}
