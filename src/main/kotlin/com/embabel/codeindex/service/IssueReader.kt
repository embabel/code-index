package com.embabel.codeindex.service

import com.embabel.common.util.loggerFor
import org.kohsuke.github.*
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Service
import java.time.Duration
import java.time.Instant
import java.time.LocalDateTime

/**
 * Service to read issues from GitHub.
 * @param token Personal access token for GitHub API, if null, connects anonymously
 * and may be rate limited.
 */
@Service
class GitHubReader(
    @param:Value("\${GITHUB_PERSONAL_ACCESS_TOKEN:#{null}}")
    private val token: String? = null,
) {

    val github: GitHub = if (token != null) GitHub.connectUsingOAuth(token) else GitHub.connectAnonymously()

    fun getRecentIssues(
        owner: String,
        repo: String,
        daysBack: Long,
        state: GHIssueState,
    ): List<GHIssue> {
        return try {
            val repository = github.getRepository("$owner/$repo")
            val since = Instant.now().minus(Duration.ofDays(daysBack))
            repository.queryIssues()
                .state(state)
                .since(since)
                .list()
                .sortedByDescending { it.updatedAt }
        } catch (e: Exception) {
            loggerFor<GitHubReader>().error("Error fetching recent issues: ${e.message}")
            emptyList()
        }
    }

//    // Search for recently updated issues across all repositories you have access to
//    fun searchRecentIssues(hoursBack: Int = 24, state: String = "open"): List<GHIssue> {
//        return try {
//            val since = LocalDateTime.now().minusHours(hoursBack.toLong())
//            val sinceString = since.toString() + "Z" // ISO format
//
//            github.searchIssues()
//                .q("updated:>=$sinceString state:$state")
//                .sort(GHIssueSearchBuilder.Sort.UPDATED)
//                .order(GHDirection.DESC)
//                .list()
//                .take(100) // Limit results
//                .toList()
//        } catch (e: Exception) {
//            println("Error searching recent issues: ${e.message}")
//            emptyList()
//        }
//    }

    // Get recently updated issues for repositories you're involved in
    fun getMyRecentIssues(hoursBack: Int = 24): List<GHIssue> {
        return try {
            val since = LocalDateTime.now().minusHours(hoursBack.toLong())
            val sinceString = since.toString() + "Z"

            // Search for issues involving the authenticated user
            github.searchIssues()
                .q("updated:>=$sinceString involves:${github.myself.login}")
                .sort(GHIssueSearchBuilder.Sort.UPDATED)
                .order(GHDirection.DESC)
                .list()
                .take(50)
                .toList()
        } catch (e: Exception) {
            println("Error fetching my recent issues: ${e.message}")
            emptyList()
        }
    }
}