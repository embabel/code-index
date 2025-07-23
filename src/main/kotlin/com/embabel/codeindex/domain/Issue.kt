package com.embabel.codeindex.domain

import com.embabel.agent.rag.Embedded
import com.embabel.agent.rag.Embedding
import com.embabel.agent.rag.MappedEntity
import org.kohsuke.github.GHIssueState
import org.neo4j.ogm.annotation.Id
import org.neo4j.ogm.annotation.NodeEntity
import org.neo4j.ogm.annotation.Relationship

@NodeEntity
data class Issue(
    @Id
    val gihubId: Long,
    val title: String,
    val body: String?,
    val number: Int,
    override val embedding: Embedding? = null,
    @Relationship(type="BELONGS_TO", direction = Relationship.Direction.OUTGOING)
    val repository: Repository?,
    val state: GHIssueState,
) : Embedded, MappedEntity {

    override val id: String
        get() = gihubId.toString()

    override val description: String
        get() = body ?: title

    override val labels: Set<String>
        get() = setOf("Issue")

    override val properties: Map<String, Any>
        get() = mapOf(
            "id" to id,
            "title" to title,
            "number" to number,
            "state" to state.name,
            "repository" to (repository?.name ?: "unknown"),
        )

    override val metadata: Map<String, Any?>
        get() = emptyMap()

    override fun embeddableValue(): String  =
        """|
           |Issue 
           |repository: ${repository?.name ?: "unknown"}
           |title: $title
           |body: [$body]
           |""".trimMargin()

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


