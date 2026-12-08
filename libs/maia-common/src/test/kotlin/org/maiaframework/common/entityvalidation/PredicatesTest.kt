package org.maiaframework.common.entityvalidation

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource

class PredicatesTest {


    enum class Colour { RED, GREEN }


    @ParameterizedTest
    @ValueSource(strings = ["a@b.co", "first.last@example.com", "a+tag@sub.example.co.uk", "x@a-b.org"])
    fun `email accepts pragmatic addresses`(value: String) {
        assertThat(isValidEmail(value)).isTrue()
    }


    @ParameterizedTest
    @ValueSource(strings = ["plain", "@example.com", "a@", "a@b", "a@@b.com", "a@b@c.com", "a@.com", "a@b.", "a@b..com", "a@b.c om", "a b@c.com"])
    fun `email rejects malformed addresses`(value: String) {
        assertThat(isValidEmail(value)).isFalse()
    }


    @Test
    fun `email length limit is 254 inclusive`() {

        val domain = "@" + "d".repeat(60) + "." + "d".repeat(60) + ".com"
        val atLimit = "a".repeat(254 - domain.length) + domain

        assertThat(atLimit).hasSize(254)
        assertThat(isValidEmail(atLimit)).isTrue()
        assertThat(isValidEmail("a$atLimit")).isFalse()

    }


    @Test
    fun `email treats null and blank as valid because required-ness is a separate rule`() {
        assertThat(isValidEmail(null)).isTrue()
        assertThat(isValidEmail("  ")).isTrue()
    }


    @ParameterizedTest
    @ValueSource(strings = ["http://example.com", "https://example.com/a?b=c", "ftp://host/file", "file:///tmp/x", "jar:file:/a.jar!/"])
    fun `url accepts what java net URL accepts`(value: String) {
        assertThat(isValidUrl(value)).isTrue()
    }


    @ParameterizedTest
    @ValueSource(strings = ["example.com", "not a url", "foo://bar", "http//x"])
    fun `url rejects what java net URL rejects`(value: String) {
        assertThat(isValidUrl(value)).isFalse()
    }


    @ParameterizedTest
    @ValueSource(strings = ["http://x/a b", " http://example.com ", "http://x/{a}", "http://x/%zz", "http://x/a|b", "http://x/\"q\"", "http://x/a<b>"])
    fun `url accepts strings java net URL accepts even though URI would reject them`(value: String) {
        assertThat(isValidUrl(value)).isTrue()
    }


    @Test
    fun `url treats null and blank as valid`() {
        assertThat(isValidUrl(null)).isTrue()
        assertThat(isValidUrl("")).isTrue()
    }


    @Test
    fun `period accepts ISO-8601 periods only`() {
        assertThat(isValidPeriod("P1Y2M3D")).isTrue()
        assertThat(isValidPeriod("P2W")).isTrue()
        assertThat(isValidPeriod("1 year")).isFalse()
        assertThat(isValidPeriod("PT1H")).isFalse()
        assertThat(isValidPeriod(null)).isTrue()
        assertThat(isValidPeriod(" ")).isTrue()
    }


    @Test
    fun `enum accepts exact constant names`() {
        assertThat(isValidEnum("RED", Colour::class)).isTrue()
        assertThat(isValidEnum("red", Colour::class)).isFalse()
        assertThat(isValidEnum("BLUE", Colour::class)).isFalse()
    }


    @Test
    fun `enum can ignore case`() {
        assertThat(isValidEnum("green", Colour::class, ignoreCase = true)).isTrue()
        assertThat(isValidEnum("blue", Colour::class, ignoreCase = true)).isFalse()
    }


    @Test
    fun `enum treats null and blank as valid`() {
        assertThat(isValidEnum(null, Colour::class)).isTrue()
        assertThat(isValidEnum("  ", Colour::class)).isTrue()
    }


}
