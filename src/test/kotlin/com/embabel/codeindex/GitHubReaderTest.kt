package com.embabel.codeindex

import com.embabel.codeindex.service.GitHubReader
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.kohsuke.github.GHIssueState

class GitHubReaderTest {

    @Nested
    inner class Issues {

        @Test
        fun `test issues`() {
            val reader = GitHubReader()
            val issues = reader.getRecentIssues("embabel", "embabel-agent", 10, GHIssueState.OPEN)
            assertTrue(issues.isNotEmpty(), "Expected non-empty list of issues")
            assertTrue(issues.all { it.title.isNotEmpty() }, "All issues should have a title")
        }
    }

}