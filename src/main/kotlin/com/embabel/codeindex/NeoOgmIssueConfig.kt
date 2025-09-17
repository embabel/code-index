package com.embabel.codeindex

import org.neo4j.ogm.session.SessionFactory
import org.slf4j.LoggerFactory
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.data.neo4j.repository.config.EnableNeo4jRepositories
import org.springframework.transaction.annotation.EnableTransactionManagement

@Configuration
@EnableNeo4jRepositories
@EnableTransactionManagement
class NeoOgmIssueConfig(
//    @param:Value("\${spring.neo4j.uri}")
//    private val uri: String,
//    @param:Value("\${spring.neo4j.authentication.username}")
//    private val username: String,
//    @param:Value("\${spring.neo4j.authentication.password}")
//    private val password: String,
) {

    private val logger = LoggerFactory.getLogger(NeoOgmIssueConfig::class.java)

    /*@Bean
    fun issueConfiguration(): org.neo4j.ogm.config.Configuration {
        logger.info("Connecting to Neo4j at {} as user {}", uri, username)
        return org.neo4j.ogm.config.Configuration.Builder()
            .uri(uri)
            .credentials(username, password)
            .build()
    }*/

    // TODO override because properties binding of packages list doesn't work
    @Bean
//    @Primary
    fun sessionFactory(ogmConfiguration: org.neo4j.ogm.config.Configuration): SessionFactory {
        val sf = SessionFactory(
            ogmConfiguration,
            "com.embabel.codeindex"
        )
        logger.info("Session factory initialized with hashcode {}", sf.hashCode())
        return sf
    }

//    @Bean
//    @Primary
//    fun transactionManager(): PlatformTransactionManager {
//        return Neo4jTransactionManager(issueSessionFactory())
//    }

}