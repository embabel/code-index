package com.embabel.codeindex.service

import com.embabel.agent.rag.*
import com.embabel.agent.rag.neo.ogm.OgmCypherSearch
import com.embabel.codeindex.domain.*
import com.embabel.common.ai.model.AutoModelSelectionCriteria
import com.embabel.common.ai.model.ModelProvider
import com.embabel.common.core.types.SimilarityResult
import com.embabel.common.core.types.SimpleSimilaritySearchResult
import com.embabel.common.core.types.TextSimilaritySearchRequest
import com.embabel.common.core.types.ZeroToOne
import org.kohsuke.github.GHIssue
import org.kohsuke.github.GHIssueState
import org.neo4j.driver.internal.InternalNode
import org.neo4j.driver.internal.value.IntegerValue
import org.neo4j.ogm.session.SessionFactory
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

data class IssueSearchRequest(
    override val query: String,
    override val topK: Int = 10,
    override val similarityThreshold: ZeroToOne = .0,
    val state: GHIssueState,
) : TextSimilaritySearchRequest

/**
 * Vector index issues
 */
@Service
class IssueIndexer(
    private val gitHubReader: GitHubReader,
    private val issueRepository: IssueRepository,
    private val organizationRepository: OrganizationRepository,
    private val repositoryRepository: RepositoryRepository,
    private val cypherSearch: OgmCypherSearch,
    modelProvider: ModelProvider,
    private val sessionFactory: SessionFactory,
) : NavigableRagService /*RepositoryRagService*/ {

    private val logger = LoggerFactory.getLogger(IssueIndexer::class.java)

    private val embeddingService = modelProvider.getEmbeddingService(AutoModelSelectionCriteria)

    override fun search(ragRequest: RagRequest): RagResponse {
        val issues = findIssues(IssueSearchRequest(
            query = ragRequest.query,
            topK = ragRequest.topK,
            similarityThreshold = ragRequest.similarityThreshold,
            state = GHIssueState.ALL,
        ))
        return RagResponse(
            service = this.name,
            results = issues,
        )
    }

    override fun explore(
        retrievable: Retrievable,
        explorationRequest: ExplorationRequest
    ): Retrievable {
        if (retrievable is Issue) {
            return issueRepository.findById(retrievable.githubId, (explorationRequest as? DepthExplorationRequest)?.depth ?: 2).orElseThrow()
        }
        return retrievable
    }

     fun findById(
        id: String,
        label: String,
        explorationRequest: ExplorationRequest,
    ): Issue? {
        return when (label) {
            "Issue" -> issueRepository.findById(id.toLong(), (explorationRequest as? DepthExplorationRequest)?.depth ?: 2).orElse(null)
            else -> null
        }
    }

     fun save(entityData: EntityData): EntityData {
        return when (entityData) {
            is Issue -> issueRepository.save(entityData)
            else -> throw IllegalArgumentException("Unsupported entity type: ${entityData::class.java}")
        }
    }

    override val name: String = "Issue Indexer"

    override val description: String = "Indexes GitHub issues and allows searching for similar issues based on their embeddings."

    override fun infoString(verbose: Boolean?, indent: Int): String {
        return "Issue Indexer Service: $name, Description: $description, Model: ${embeddingService.infoString(verbose)}"
    }

    fun findIssues(issueSearchRequest: IssueSearchRequest): List<SimilarityResult<Issue>> {
        val embedding = embeddingService.model.embed(issueSearchRequest.query)
        val session = sessionFactory.openSession()
        //  CALL db.index.fulltext.queryNodes('issue_fulltext', ${'$'}queryText)
        val query = """
        CALL db.index.vector.queryNodes('issue_embeddings', ${'$'}k, ${'$'}queryVector) 
        YIELD node AS m, score 
        WHERE (${'$'}state = 'ALL' OR m.state = ${'$'}state) AND score > ${'$'}similarityThreshold
        RETURN m AS match, score
        ORDER BY score DESC
    """.trimIndent()
        val params = mapOf(
            "k" to issueSearchRequest.topK,
            "state" to issueSearchRequest.state.name,
            "queryVector" to embedding,
            "similarityThreshold" to issueSearchRequest.similarityThreshold,
        )
        logger.info("Searching for issues {} with query {}, params={}", issueSearchRequest, query, params)

        val results = session.query(query, params).queryResults()
        return results.map { record ->
            val issue = record["match"] as Issue
            val score = record["score"] as Double
            SimpleSimilaritySearchResult(issue, score)
        }
    }

    data class SimilarIssue(val githubId: Long)

    data class Cluster(
        val anchor: Issue,
        val similar: List<SimilarityResult<SimilarIssue>>,
    )

    @Transactional(readOnly = true)
    fun issueClusters(): List<Cluster> {
        val result = cypherSearch.query(
            purpose="cluster",
            query="vector_cluster",
            params = mapOf(
                "vectorIndex" to "issue_embeddings",
                "state" to GHIssueState.ALL,
                "similarityThreshold" to 0.5,
                "k" to 10,
            ),
            session = null,
            logger = logger,
        )
        return result.map { row ->
            val anchor = row["anchor"] as Issue
            val similarIssues = (row["similarIssues"]) as Array<Map<String, Any>>
            val similar = similarIssues.map { issueMap ->
                // TODO This is messy
                val inode = issueMap["match"] as InternalNode
                val matchId = inode.get("githubId") as IntegerValue

                val score = issueMap["score"] as Double
//                issueRepository.findById(matchId.asLong())
                SimpleSimilaritySearchResult(SimilarIssue(matchId.asLong()), score)
            }
            Cluster(anchor, similar)
        }
    }

    @Transactional
    fun indexIssues(
        owner: String,
        repo: String,
    ): List<Issue> {
        logger.info("Querying issues for {}/{}", owner, repo)
        val issues = gitHubReader.getRecentIssues(owner, repo, daysBack=7, state = GHIssueState.ALL)
        logger.info("Found {} issues for {}/{}. Indexing and persisting...", issues.size, owner, repo)

        val indexed = issues.map { issue ->
            logger.info("Issue: {}: {}", issue.title, issue.htmlUrl)
            val embeddingBasis = (issue.body ?: "").ifBlank { issue.title }
            val embedding = embeddingService.model.embed(embeddingBasis)
             saveIssue(issue, embedding)
        }
        return indexed
    }

    private fun findOrSaveOrganization(name: String): Organization {
        return organizationRepository.findById(name).orElse(run {
            val gho = gitHubReader.github.getOrganization(name)
            val newOrganization = Organization(
                name = gho.login,
            )
            organizationRepository.save(newOrganization)
        })
    }

    private fun findOrSaveRepository(id: Long): Repository {
        return repositoryRepository.findById(id).orElse(run {
            val ghr = gitHubReader.github.getRepositoryById(id)
            val owner = findOrSaveOrganization(ghr.owner.name)
            val newRepository = Repository(
                id = ghr.id,
                name = ghr.name,
                owner = owner
            )
            repositoryRepository.save(newRepository)
        })
    }

    fun saveIssue(issue: GHIssue, embedding: Embedding): Issue {
        val repository: Repository = findOrSaveRepository(issue.repository.id)
        val newIssue = Issue(
            githubId = issue.id,
            title = issue.title,
            body = issue.body,
            number = issue.number,
            repository = repository,
            state = issue.state,
            embedding = embedding,
        )
        return issueRepository.save(newIssue)
    }
}

private fun String.sanitizeFulltextQuery(): String {
    return this
        .replace(Regex("[\":\\\\]"), " ")  // Replace colons, quotes, and backslashes
        .replace(Regex("\\s+"), " ")       // Replace multiple spaces with single space
        .trim()
}