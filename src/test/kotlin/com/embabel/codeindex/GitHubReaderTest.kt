package com.embabel.codeindex

import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class GitHubReaderTest {

    @Nested
    inner class Issues {

        @Test
        fun `test issues`() {
            val reader = GitHubReader()
            val issues = reader.getRecentIssues("embabel", "embabel-agent")
            assertTrue(issues.isNotEmpty(), "Expected non-empty list of issues")
            assertTrue(issues.all { it.title.isNotEmpty() }, "All issues should have a title")
        }
    }

}