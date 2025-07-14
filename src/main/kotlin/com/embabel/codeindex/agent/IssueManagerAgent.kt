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
import com.embabel.common.ai.model.LlmOptions
import com.embabel.common.core.types.SimilarityResult
import org.kohsuke.github.GHIssueState
import org.springframework.boot.context.properties.ConfigurationProperties

data class MatchingIssues(
    val issues: List<SimilarityResult<Issue>>
)

data class IssueSummary(
    val text: String,
)

@ConfigurationProperties("issue.manager")
data class IssueManagerConfig(
    val queryModel : String,
    val summaryModel: String,
)

@Agent(description = "GitHub issue manager")
class IssueManagerAgent(
    private val issueIndexer: IssueIndexer,
    private val config: IssueManagerConfig,
) {

    @Action
    fun searchForMatchingIssues(userInput: UserInput, context: OperationContext): MatchingIssues {
        val searchQuery = context.promptRunner(LlmOptions.fromModel(config.queryModel))
            .generateText("""
            Given this user input, search for GitHub issues that match the query.
            User input: ${userInput.content}
        """.trimIndent())
        val issues = issueIndexer.findIssues(IssueSearchRequest(searchQuery, topK = 10, similarityThreshold = 0.0, state = GHIssueState.ALL))
        return MatchingIssues(issues)
    }

    @Action
    @AchievesGoal("Issues have been summarized")
    fun summarizeIssues(issues: MatchingIssues, context: OperationContext): IssueSummary {
        val summary = context.promptRunner(LlmOptions.fromModel(config.summaryModel))
            .createObject<IssueSummary>("""
            Summarize the following issues:
            ${issues.issues.joinToString("\n") { it.match.title + " (" + it.match.number + ")" }}
        """.trimIndent())
        return summary
    }
}