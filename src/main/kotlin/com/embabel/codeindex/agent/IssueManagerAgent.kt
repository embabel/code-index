package com.embabel.codeindex.agent

import com.embabel.agent.api.annotation.AchievesGoal
import com.embabel.agent.api.annotation.Action
import com.embabel.agent.api.annotation.Agent
import com.embabel.agent.api.common.OperationContext
import com.embabel.agent.api.common.createObject
import com.embabel.agent.domain.io.UserInput
import com.embabel.codeindex.domain.Issue
import com.embabel.codeindex.service.IssueIndexer
import com.embabel.codeindex.service.IssueSearchRequest
import com.embabel.common.core.types.SimilarityResult

data class MatchingIssues(
    val issues: List<SimilarityResult<Issue>>
)

data class IssueSummary(
    val text: String,
)

@Agent(description = "GitHub issue manager")
class IssueManagerAgent(
    private val issueIndexer: IssueIndexer,
) {

    @Action
    fun searchForMatchingIssues(userInput: UserInput, context: OperationContext): MatchingIssues {
        val searchQuery = context.promptRunner().createObject<IssueSearchRequest>("""
            Given this user input, search for GitHub issues that match the query.
            User input: ${userInput.content}
        """.trimIndent())
        val issues = issueIndexer.findIssues(searchQuery)
        return MatchingIssues(issues)
    }

    @Action
    @AchievesGoal("Issues have been summarized")
    fun summarizeIssues(issues: MatchingIssues, context: OperationContext): IssueSummary {
        val summary = context.promptRunner().createObject<IssueSummary>("""
            Summarize the following issues:
            ${issues.issues.joinToString("\n") { it.match.title + " (" + it.match.number + ")" }}
        """.trimIndent())
        return summary
    }
}