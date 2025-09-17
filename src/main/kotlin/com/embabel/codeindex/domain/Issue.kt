package com.embabel.codeindex.domain

import com.embabel.agent.rag.neo.ogm.OgmMappedNamedAndDescribedEntity
import org.kohsuke.github.GHIssueState
import org.neo4j.ogm.annotation.Id
import org.neo4j.ogm.annotation.NodeEntity
import org.neo4j.ogm.annotation.Relationship

@NodeEntity
data class Issue(
    val githubId: Long,
    val title: String,
    val body: String?,
    val number: Int,
    @Relationship(type = "BELONGS_TO", direction = Relationship.Direction.OUTGOING)
    val repository: Repository?,
    val state: GHIssueState,
    val url: String,
) : OgmMappedNamedAndDescribedEntity(
    // TODO fix URI
    name = title, id = githubId.toString(), uri = null,
) {

    private constructor(
    ) : this(
        githubId = -1,
        title = "",
        body = null,
        number = -1,
        repository = null,
        state = GHIssueState.ALL,
        url = "",
    )

    override val description
        get() =
            """
                Title: $title
                Body:
                $body
            """.trimIndent()

    override fun infoString(verbose: Boolean?, indent: Int): String =
        if (verbose == true)
            """|
           |Issue 
           |repository: ${repository?.name ?: "unknown"}
           |title: $title
           |body: [$body]
           |""".trimMargin()
        else
            "#$number: $title"

}


@NodeEntity
data class Repository(
    @Id
    val id: Long,
    val name: String,
    val cloneUrl: String,
    @Relationship(type = "BELONGS_TO", direction = Relationship.Direction.OUTGOING)
    val owner: Organization?,
)

@NodeEntity
data class Organization(
    @Id
    val name: String,
)


