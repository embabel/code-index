package com.embabel.codeindex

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
) {

    @ShellMethod("Index issues")
    fun index(): String {
        val indexed = issueIndexer.indexIssues("embabel", "embabel-agent")
        return "Indexed ${indexed.size} issues."
    }

    @ShellMethod("create developers")
    fun devs() {
        val devs = listOf(
            Developer("Rod", "team lead and chief architect, hands on, handles toughest issues and especially design decisions"),
            Developer("Alex", "Spring/Kotlin engineer who set up all Maven builds and CI/CD"),
            Developer("Arjen", "Brilliant former core Spring developer"),
            Developer("Igor", "Helps Alex with some tasks"),
            Developer("Jim", "Docker expert, also knows Kotlin and Java"),
            Developer("Jasper", "Knows Spring and Kotlin, expert on Neo4j and graph databases"),
        )
        developerRepository.saveAll(devs)
    }

    @ShellMethod("Issue clusters")
    fun clusters(): String {
        val clusters = issueIndexer.issueClusters()
        return clusters.joinToString("\n") { cluster ->
           "${cluster.similar.size} - Cluster from ${cluster.anchor.title} to ${cluster.similar.joinToString(", ")}"
        }
    }

    @ShellMethod("Search issues")
    fun search(query: String): String {
        val isr = IssueSearchRequest(
            query=query,
            topK=10,
            similarityThreshold=0.0,
            state=GHIssueState.OPEN,
        )
        val results = issueIndexer.findIssues(isr)
        if (results.isEmpty()) {
            return "No issues found for query: $query"
        }
        return results.joinToString("\n") { "${it.match.title} (${it.match.number}): ${it.score}" }
    }

}

