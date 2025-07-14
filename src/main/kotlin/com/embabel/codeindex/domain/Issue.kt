package com.embabel.codeindex.domain

import org.kohsuke.github.GHIssueState
import org.neo4j.ogm.annotation.Id
import org.neo4j.ogm.annotation.NodeEntity
import org.neo4j.ogm.annotation.Relationship

typealias Embedding = FloatArray

interface Embedded {

    val embedding: Embedding?

}

@NodeEntity
data class Issue(
    @Id
    val id: Long,
    val title: String,
    val body: String?,
    val number: Int,
    override val embedding: Embedding? = null,
    @Relationship(type="BELONGS_TO", direction = Relationship.Direction.OUTGOING)
    val repository: Repository?,
    val state: GHIssueState,
) : Embedded {

    /**
     * Allows us to change embedding of an existing object, while retaining identity.
     */
    fun withEmbedding(embedding: Embedding): Issue {
        return this.copy(embedding = embedding)
    }

}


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


