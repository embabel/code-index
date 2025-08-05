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
import org.springframework.shell.standard.ShellComponent
import org.springframework.shell.standard.ShellMethod

@ShellComponent
class CodeIndexShell(
    private val issueIndexer: IssueIndexer,
    private val developerRepository: DeveloperRepository,
    private val agentPlatform: AgentPlatform,
) {

    @ShellMethod("Persist developers")
    fun devs() {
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

    @ShellMethod("Index issues")
    fun index(): String {
        val indexed = issueIndexer.indexIssues("embabel", "embabel-agent")
        return "Indexed ${indexed.size} issues."
    }

    @ShellMethod("Process issues")
    fun process(query: String): String {
        // Invoke an agent to process issues
        val agent = AgentInvocation.create<IssueActionSummary>(agentPlatform)
        val actionSummary = agent.invoke(UserInput(query))
        return actionSummary.toString()
    }

    @ShellMethod("Issue clusters")
    fun clusters(): String {
        val clusters = issueIndexer.issueClusters()
        return clusters.joinToString("\n") { cluster ->
            "${cluster.similar.size} - Cluster from ${cluster.anchor.infoString()} to ${
                cluster.similar.joinToString(", ") { it.match.infoString() }
            }"
        }
    }

    @ShellMethod("Search for issues using natural language")
    fun search(query: String): String {
        val isr = IssueSearchRequest(
            query = query,
            topK = 10,
            similarityThreshold = 0.0,
            state = GHIssueState.OPEN,
        )
        val similaritySearchResults = issueIndexer.findIssues(isr)
        if (similaritySearchResults.isEmpty()) {
            return "No issues found for query: $query"
        }
        return "Issues:\n\n" + (similaritySearchResults.mapIndexed { i, it -> "(${i + 1}): ${it.match.title} (#${it.match.number}): ${it.score}" }).joinToString(
            "\n"
        )
    }

}

