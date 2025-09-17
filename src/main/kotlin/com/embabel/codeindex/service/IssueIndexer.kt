package com.embabel.codeindex.service

import com.embabel.agent.rag.Cluster
import com.embabel.codeindex.domain.Issue
import com.embabel.common.core.types.SimilarityResult
import org.kohsuke.github.GHIssue

interface IssueIndexer {

    /**
     * Search issues we already have
     */
    fun searchIssues(issueSearchRequest: IssueSearchRequest): List<SimilarityResult<Issue>>

    fun issueClusters(): List<Cluster<Issue>>

    /**
     * Index issues
     */
    fun indexIssues(ghIssues: List<GHIssue>): List<Issue>

}