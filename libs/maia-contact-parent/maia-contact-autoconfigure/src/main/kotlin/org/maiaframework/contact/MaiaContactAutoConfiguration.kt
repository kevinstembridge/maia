package org.maiaframework.contact

import org.maiaframework.jdbc.JdbcOps
import org.springframework.boot.autoconfigure.AutoConfiguration
import org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration
import org.springframework.context.annotation.Bean
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate
import javax.sql.DataSource


@AutoConfiguration(after = [DataSourceAutoConfiguration::class])
class MaiaContactAutoConfiguration {


    @Bean
    fun contactMechanismRepo(dataSource: DataSource): ContactMechanismRepo {

        return ContactMechanismRepo(ContactMechanismDao(ContactMechanismEntityFieldConverter(), jdbcOps(dataSource)))

    }


    @Bean
    fun postalAddressRepo(dataSource: DataSource): PostalAddressRepo {

        return PostalAddressRepo(PostalAddressDao(PostalAddressEntityFieldConverter(), jdbcOps(dataSource)))

    }


    @Bean
    fun contactMechanismApplicationRepo(dataSource: DataSource): ContactMechanismApplicationRepo {

        val dao = ContactMechanismApplicationDao(ContactMechanismApplicationEntityFieldConverter(), jdbcOps(dataSource))
        return ContactMechanismApplicationRepo(dao)

    }


    @Bean
    fun geographicBoundaryRepo(dataSource: DataSource): GeographicBoundaryRepo {

        return GeographicBoundaryRepo(GeographicBoundaryDao(GeographicBoundaryEntityFieldConverter(), jdbcOps(dataSource)))

    }


    @Bean
    fun postalAddressBoundaryRepo(dataSource: DataSource): PostalAddressBoundaryRepo {

        val dao = PostalAddressBoundaryDao(PostalAddressBoundaryEntityFieldConverter(), jdbcOps(dataSource))
        return PostalAddressBoundaryRepo(dao)

    }


    @Bean
    fun geographicBoundaryByNameDao(dataSource: DataSource): GeographicBoundaryByNameDao {

        return GeographicBoundaryByNameDao(jdbcOps(dataSource))

    }


    @Bean
    fun postalAddressService(
        postalAddressRepo: PostalAddressRepo,
        postalAddressBoundaryRepo: PostalAddressBoundaryRepo,
        geographicBoundaryRepo: GeographicBoundaryRepo,
        geographicBoundaryByNameDao: GeographicBoundaryByNameDao,
    ): PostalAddressService {

        return PostalAddressService(
            postalAddressRepo,
            postalAddressBoundaryRepo,
            geographicBoundaryRepo,
            geographicBoundaryByNameDao,
        )

    }


    @Bean
    fun contactMechanismApplicationService(
        contactMechanismApplicationRepo: ContactMechanismApplicationRepo,
    ): ContactMechanismApplicationService {

        return ContactMechanismApplicationService(contactMechanismApplicationRepo)

    }


    @Bean
    fun geographicBoundaryService(geographicBoundaryRepo: GeographicBoundaryRepo): GeographicBoundaryService {

        return GeographicBoundaryService(geographicBoundaryRepo)

    }


    private fun jdbcOps(dataSource: DataSource): JdbcOps {

        return JdbcOps(NamedParameterJdbcTemplate(dataSource))

    }


}
