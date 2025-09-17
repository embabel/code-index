package com.embabel.codeindex.service

import com.embabel.agent.rag.*
import com.embabel.agent.rag.neo.ogm.OgmCypherSearch
import com.embabel.codeindex.domain.*
import com.embabel.common.core.types.HasInfoString
import com.embabel.common.core.types.SimilarityResult
import com.embabel.common.core.types.TextSimilaritySearchRequest
import com.embabel.common.core.types.ZeroToOne
import org.kohsuke.github.GHIssue
import org.kohsuke.github.GHIssueState
import org.kohsuke.github.GitHub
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
class NeoOgmIssueIndexer(
    private val gitHub: GitHub,
    private val issueRepository: IssueRepository,
    private val organizationRepository: OrganizationRepository,
    private val repositoryRepository: RepositoryRepository,
    private val cypherSearch: OgmCypherSearch,
    private val store: WritableContentElementRepository,
    private val ragService: RagService,
    private val sessionFactory: SessionFactory,
) : IssueIndexer, HasInfoString {

    private val logger = LoggerFactory.getLogger(NeoOgmIssueIndexer::class.java)

//    @Transactional(readOnly = true)
//    override fun search(ragRequest: RagRequest): RagResponse {
//        val issues = searchIssues(
//            IssueSearchRequest(
//                query = ragRequest.query,
//                topK = ragRequest.topK,
//                similarityThreshold = ragRequest.similarityThreshold,
//                state = GHIssueState.ALL,
//            )
//        )
//        return RagResponse(
//            service = this.name,
//            results = issues,
//        )
//    }

    fun explore(
        retrievable: Retrievable,
        explorationRequest: ExplorationRequest
    ): Retrievable {
        if (retrievable is Issue) {
            return issueRepository.findById(
                retrievable.githubId.toString(),
                (explorationRequest as? DepthExplorationRequest)?.depth ?: 2
            ).orElseThrow()
        }
        return retrievable
    }

    fun findById(
        id: String,
        label: String,
        explorationRequest: ExplorationRequest,
    ): Issue? {
        return when (label) {
            "Issue" -> issueRepository.findById(
                id,
                (explorationRequest as? DepthExplorationRequest)?.depth ?: 2
            ).orElse(null)

            else -> null
        }
    }

    val name: String = "Issue Indexer"

    val description: String =
        "Indexes GitHub issues and allows searching for similar issues based on their embeddings."

    override fun infoString(verbose: Boolean?, indent: Int): String {
        return "Issue Indexer Service: $name, Description: $description}"
    }

    @Transactional(readOnly = true)
    override fun searchIssues(issueSearchRequest: IssueSearchRequest): List<SimilarityResult<Issue>> {
        val issues = ragService.search(
            RagRequest(
                query = issueSearchRequest.query.sanitizeFulltextQuery(),
                topK = issueSearchRequest.topK,
                similarityThreshold = issueSearchRequest.similarityThreshold,
                contentElementSearch = ContentElementSearch.NONE,
                entitySearch = TypedEntitySearch(Issue::class.java),
            )
        )
        return issues.results.filter {
            it.match is Issue
        }
            .filter {
                (it.match as Issue).state == issueSearchRequest.state || issueSearchRequest.state == GHIssueState.ALL
            } as List<SimilarityResult<Issue>>
    }

    @Transactional(readOnly = true)
    override fun issueClusters(): List<Cluster<Issue>> {
        return cypherSearch.findClusters(
            ClusterRetrievalRequest(
                entitySearch = TypedEntitySearch(Issue::class.java),
                similarityThreshold = 0.6,
                topK = 10,
            )
        )
    }

    @Transactional
    override fun indexIssues(
        ghIssues: List<GHIssue>,
    ): List<Issue> {
        logger.info("Passed {} issues. Persisting and vector indexing...", ghIssues.size)

        val indexed = ghIssues.mapNotNull { ghIssue ->
            logger.info("Issue: {}: {}", ghIssue.title, ghIssue.htmlUrl)
            if (issueRepository.existsById(ghIssue.id.toString())) {
                logger.info("Issue {} - #{} already indexed, skipping.", ghIssue.title, ghIssue.number)
                return@mapNotNull null
            }
            saveIssue(ghIssue)
        }
        return indexed
    }

    private fun findOrSaveOrganization(name: String): Organization {
        return organizationRepository.findById(name).orElse(run {
            val gho = gitHub.getOrganization(name)
            val newOrganization = Organization(
                name = gho.login,
            )
            organizationRepository.save(newOrganization)
        })
    }

    private fun findOrSaveRepository(id: Long): Repository {
        return repositoryRepository.findById(id).orElse(run {
            val ghr = gitHub.getRepositoryById(id)
            val owner = findOrSaveOrganization(ghr.owner.name)
            val newRepository = Repository(
                id = ghr.id,
                name = ghr.name,
                owner = owner,
                cloneUrl = ghr.httpTransportUrl,
            )
            repositoryRepository.save(newRepository)
        })
    }

    /**
     * Save a GH issue as our issue
     */
    fun saveIssue(issue: GHIssue): Issue {
        val repository: Repository = findOrSaveRepository(issue.repository.id)
        val newIssue = Issue(
            githubId = issue.id,
            title = issue.title,
            body = issue.body,
            number = issue.number,
            repository = repository,
            state = issue.state,
            url = issue.htmlUrl.toString(),
        )
        val saved = issueRepository.save(newIssue)
        store.onNewRetrievables(listOf(saved))
        return saved
    }
}

private fun String.sanitizeFulltextQuery(): String {
    return this
        .replace(Regex("[\":\\\\]"), " ")  // Replace colons, quotes, and backslashes
        .replace(Regex("\\s+"), " ")       // Replace multiple spaces with single space
        .trim()
}