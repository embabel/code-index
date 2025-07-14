package com.embabel.codeindex

import com.embabel.codeindex.domain.Issue
import com.embabel.codeindex.domain.IssueRepository
import org.springframework.shell.standard.ShellComponent
import org.springframework.shell.standard.ShellMethod

@ShellComponent
class CodeIndexShell(
    private val gitHubReader: GitHubReader,
    private val issueRepository: IssueRepository,
) {

    @ShellMethod("Hello world command")
    fun index(): String {
        val issues = gitHubReader.getRecentIssues("embabel", "embabel-agent", 240)
        issues.forEach { issue ->
            println("Issue: ${issue.title} - ${issue.htmlUrl}")
            val issue = Issue(id = issue.id,
                title = issue.title,
                number = issue.number,
                repository = issue.repository?.let { repo ->
                    com.embabel.codeindex.domain.Repository(
                        id = repo.id,
                        name = repo.name,
                        owner = com.embabel.codeindex.domain.Organization(name = repo.owner.login)
                    )
                } ?: throw IllegalArgumentException("Repository information is missing for issue ${issue.id}")
            )
            issueRepository.save(issue)
        }
        return "Indexed ${issues.size} issues."
    }

}