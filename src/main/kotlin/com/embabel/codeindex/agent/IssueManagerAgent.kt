package com.embabel.codeindex.agent

import com.embabel.agent.api.annotation.AchievesGoal
import com.embabel.agent.api.annotation.Action
import com.embabel.agent.api.annotation.Agent
import com.embabel.agent.api.annotation.Export
import com.embabel.agent.api.common.OperationContext
import com.embabel.agent.api.common.PromptRunner
import com.embabel.agent.api.common.createObject
import com.embabel.agent.core.CoreToolGroups
import com.embabel.agent.domain.io.UserInput
import com.embabel.codeindex.domain.Developer
import com.embabel.codeindex.domain.DeveloperRepository
import com.embabel.codeindex.domain.Issue
import com.embabel.codeindex.service.IssueSearchRequest
import com.embabel.codeindex.service.NeoOgmIssueIndexer
import com.embabel.common.ai.model.LlmOptions
import com.embabel.common.core.types.SimilarityResult
import org.kohsuke.github.GHIssueState
import org.slf4j.LoggerFactory
import org.springframework.boot.context.properties.ConfigurationProperties

data class MatchingIssues(
    val issues: List<SimilarityResult<Issue>>
)

data class ResearchedIssue(
    val issue: Issue,
    val background: String,
    val difficultyOfSolving: Int,
    val actionPlan: String,
) {

    fun assignToDeveloper(developer: Developer) {
        println("************ Assigning issue ${issue.title}: ${issue.number} to developer $developer")
    }
}

data class ResearchedIssues(
    val issues: List<ResearchedIssue>
)

data class DeveloperChoice(
    val developer: Developer,
    val reason: String,
)

data class AssignedIssue(
    val researchedIssue: ResearchedIssue,
    val developer: DeveloperChoice?,
)

data class IssueActionSummary(
    val text: String,
    val issuesToAction: List<AssignedIssue>,
)


@ConfigurationProperties("issue.manager")
data class IssueManagerConfig(
    val queryModel: String,
    val summaryModel: String,
)

@Agent(description = "GitHub issue manager")
class IssueManagerAgent(
    private val issueIndexer: NeoOgmIssueIndexer,
    private val config: IssueManagerConfig,
    private val developerRepository: DeveloperRepository,
) {

    private val logger = LoggerFactory.getLogger(IssueManagerAgent::class.java)

    @Action
    fun searchForMatchingIssues(userInput: UserInput, context: OperationContext): MatchingIssues {
        val searchQuery = context
            .ai()
            .withLlm(LlmOptions.withModel(config.queryModel))
            .generateText(
                """
            Given this user input, search for GitHub issues that match the query.
            User input: ${userInput.content}
        """.trimIndent()
            )
        val issues = issueIndexer.searchIssues(
            IssueSearchRequest(
                searchQuery,
                topK = 10,
                similarityThreshold = 0.0,
                state = GHIssueState.OPEN
            )
        )
        return MatchingIssues(issues)
    }

    @Action
    fun researchIssues(issues: MatchingIssues, context: OperationContext): ResearchedIssues {
        val pr = context
            .ai()
            .withLlm(config.summaryModel)
            .withToolGroup(CoreToolGroups.WEB)
        val researchedIssues: List<ResearchedIssue> = context.parallelMap(issues.issues, maxConcurrency = 5) { issue ->
            pr.createObject(
                """
            Research the following issue:
            ${issue.match.title} (${issue.match.number}) 
            ${issue.match.body}
            Do web research to find relevant information about this issue.
            Assess the difficulty of solving this issue on a scale from 1 to 10, where 1 is very easy and 10 is very difficult.
            Create an action plan in no more than 50 words.
        """.trimIndent()
            )
        }
        return ResearchedIssues(researchedIssues)
    }

    @Action
    @AchievesGoal(
        description = "Issues have been processed",
        export = Export(
            remote = true,
            startingInputTypes = [UserInput::class],
        )
    )
    fun processIssues(issues: ResearchedIssues, context: OperationContext): IssueActionSummary {
        val actionList = issues.issues.filter { it.difficultyOfSolving < 5 }
        val summary = context
            .ai()
            .withLlm(config.summaryModel)
            .generateText(
                """
            Summarize the following issues that are easy to solve:
            ${actionList.joinToString("\n") { "${it.issue.title} (${it.issue.number}) - Difficulty: ${it.difficultyOfSolving}" }}
        """.trimIndent()
            )
        val allDevs = developerRepository.findAll()
        val assignedIssues = context.parallelMap(actionList, maxConcurrency = 5) { issue ->
            val developerChoice = findAppropriateDeveloper(
                issue.issue,
                context.promptRunner(LlmOptions.fromModel(config.summaryModel)),
                allDevs
            )
            if (developerChoice != null) {
                issue.assignToDeveloper(developerChoice.developer) // Assign to a developer, could be parameterized
            }
            AssignedIssue(issue, developerChoice)
        }

        return IssueActionSummary(
            text = summary,
            issuesToAction = assignedIssues,
        )
    }

    private fun findAppropriateDeveloper(
        issue: Issue,
        promptRunner: PromptRunner,
        developers: Iterable<Developer>
    ): DeveloperChoice? {
        data class DeveloperNameChoice(val name: String, val reason: String)

        val prompt = """
            Given the issue title and body, suggest a developer who would be best suited to solve this issue.
            Issue title: ${issue.title}
            Issue body: ${issue.body}
            Available developers: \n${developers.joinToString("\n\t-") { dev -> "Developer name: [${dev.name}], skills=[${dev.skillSet}]" }}
        """.trimIndent()
        val developerNameChoice = promptRunner.createObject<DeveloperNameChoice>(prompt)
        logger.info("Developer choice $developerNameChoice for issue: ${issue.title} (${issue.number})")
        return developers.firstOrNull { it.name == developerNameChoice.name }
            ?.let { dev -> DeveloperChoice(dev, developerNameChoice.reason) }
    }
}