package com.embabel.codeindex.domain

import org.neo4j.ogm.annotation.Id
import org.neo4j.ogm.annotation.NodeEntity
import org.springframework.data.neo4j.repository.Neo4jRepository

@NodeEntity
data class Developer(
    @Id
    val name: String,
    val skillSet: String,
)

interface DeveloperRepository: Neo4jRepository<Developer, String>