package com.embabel.codeindex

import com.embabel.codeindex.domain.Developer
import com.embabel.codeindex.domain.DeveloperRepository
import com.embabel.codeindex.service.IssueIndexer
import com.embabel.codeindex.service.IssueSearchRequest
import org.kohsuke.github.GHIssueState
import org.slf4j.LoggerFactory
import org.springframework.shell.standard.ShellComponent
import org.springframework.shell.standard.ShellMethod

@ShellComponent
class CodeIndexShell(
    private val issueIndexer: IssueIndexer,
    private val developerRepository: DeveloperRepository,
) {

    private val logger = LoggerFactory.getLogger(CodeIndexShell::class.java)

    @ShellMethod("Index issues")
    fun index(): String {
        val indexed = issueIndexer.indexIssues("embabel", "embabel-agent")
        return "Indexed ${indexed.size} issues."
    }

    @ShellMethod("create developers")
    fun devs() {
        val devs = listOf(
            Developer("Alice", "Spring guru"),
            Developer("Bob", "Configuration supremo"),
            Developer("Charlie", "Database wizard"),
            Developer("Diana", "Frontend specialist"),
        )
        developerRepository.saveAll(devs)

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

