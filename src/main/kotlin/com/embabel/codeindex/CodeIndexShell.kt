package com.embabel.codeindex

import com.embabel.agent.api.common.autonomy.AgentInvocation
import com.embabel.agent.core.AgentPlatform
import com.embabel.agent.domain.io.UserInput
import com.embabel.codeindex.agent.IssueActionSummary
import com.embabel.codeindex.domain.Developer
import com.embabel.codeindex.domain.DeveloperRepository
import com.embabel.codeindex.service.IssueIndexer
import com.embabel.codeindex.service.IssueSearchRequest
import org.kohsuke.github.GHIssueState
import org.kohsuke.github.GitHub
import org.springframework.shell.standard.ShellComponent
import org.springframework.shell.standard.ShellMethod
import org.springframework.shell.standard.ShellOption
import java.time.Duration
import java.time.Instant

@ShellComponent
class CodeIndexShell(
    private val issueIndexer: IssueIndexer,
    private val developerRepository: DeveloperRepository,
    private val agentPlatform: AgentPlatform,
    private val gitHub: GitHub,
) {

    @ShellMethod("Persist developers")
    fun developers() {
        val devs = listOf(
            Developer(
                "Rod",
                "team lead and chief architect, hands on, handles toughest issues and especially design decisions"
            ),
            Developer("Alex", "Spring/Kotlin engineer who set up all Maven builds and CI/CD"),
            Developer("Arjen", "Brilliant former core Spring developer"),
            Developer("Igor", "Helps Alex with some tasks"),
            Developer("Jim", "Docker expert, also knows Kotlin and Java"),
            Developer("Jasper", "Knows Spring and Kotlin, expert on Neo4j and graph databases"),
            Developer("Hadi", "Experienced Spring developer, has worked on A2A support and plan validation"),
            Developer("Arnaud", "Has worked on Bedrock integration"),
            Developer("Dan", "Google architect working on Gemini integration"),
        )
        val saved = developerRepository.saveAll(devs)
        println("Persisted ${devs.size} developers:\n\t${saved.joinToString("\n\t")}")
    }

    @ShellMethod("Index issues in a GitHub repository")
    fun indexRepo(
        @ShellOption(help = "owner", defaultValue = "embabel")
        owner: String = "embabel",
        @ShellOption(help = "repo", defaultValue = "embabel-agent")
        repo: String,
        @ShellOption(help = "days back", defaultValue = "30")
        daysBack: Long = 30,
    ): String {
        val repository = gitHub.getRepository("$owner/$repo")
        val since = Instant.now().minus(Duration.ofDays(daysBack))
        println("Retrieving GitHub issues for $owner/$repo in last $daysBack days")

        val ghIssues = repository.queryIssues()
            .state(GHIssueState.OPEN)
            .since(since)
            .list()
            .sortedByDescending { it.updatedAt }
        println("Found ${ghIssues.size} issues to index")

        val indexed = issueIndexer.indexIssues(ghIssues)
        return "Indexed ${indexed.size} issues."
    }

    @ShellMethod("Process issues")
    fun processIssues(query: String): String {
        // Invoke an agent to process issues
        val agent = AgentInvocation.create<IssueActionSummary>(agentPlatform)
        val actionSummary = agent.invoke(UserInput(query))
        return actionSummary.toString()
    }

    @ShellMethod("Show issue clusters")
    fun issueClusters(): String {
        val clusters = issueIndexer.issueClusters()
        return clusters.joinToString("\n") { cluster ->
            "${cluster.similar.size} - Cluster from ${cluster.anchor.infoString()} to >> ${
                cluster.similar.joinToString(", ") { it.match.infoString() }
            }"
        }
    }

    @ShellMethod("Search for issues using natural language")
    fun searchIssues(query: String): String {
        val isr = IssueSearchRequest(
            query = query,
            topK = 10,
            similarityThreshold = 0.0,
            state = GHIssueState.OPEN,
        )
        val similaritySearchResults = issueIndexer.searchIssues(isr)
        if (similaritySearchResults.isEmpty()) {
            return "No issues found for query: $query"
        }
        return "Issues:\n\n" + (similaritySearchResults.mapIndexed { i, it -> "(${i + 1}): ${it.match.title} (#${it.match.number}): ${it.score}" }).joinToString(
            "\n"
        )
    }

}

