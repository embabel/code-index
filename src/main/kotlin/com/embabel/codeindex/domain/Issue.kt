package com.embabel.codeindex.domain

import org.kohsuke.github.GHIssue
import org.neo4j.ogm.annotation.Id
import org.neo4j.ogm.annotation.NodeEntity
import org.neo4j.ogm.annotation.Relationship
import org.springframework.data.neo4j.repository.Neo4jRepository

@NodeEntity
data class Issue(
    @Id
    val id: Long,
    val title: String,
    val number: Int,
    @Relationship(type="BELONGS_TO", direction = Relationship.Direction.OUTGOING)
    val repository: Repository,
)



@NodeEntity
data class Repository(
    @Id
    val id: Long,
    val name: String,
    @Relationship(type="BELONGS_TO", direction = Relationship.Direction.OUTGOING)
    val owner: Organization,
)

@NodeEntity
data class Organization(
    @Id
    val name: String,
)
