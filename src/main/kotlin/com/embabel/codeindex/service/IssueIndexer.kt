package com.embabel.codeindex.service

import com.embabel.agent.rag.EntityCluster
import com.embabel.codeindex.domain.Issue
import com.embabel.common.core.types.SimilarityResult
import org.kohsuke.github.GHIssue

interface IssueIndexer {

    /**
     * Search issues we already have
     */
    fun searchIssues(issueSearchRequest: IssueSearchRequest): List<SimilarityResult<Issue>>

    fun issueClusters(): List<EntityCluster<Issue>>

    /**
     * Index issues
     */
    fun indexIssues(ghIssues: List<GHIssue>): List<Issue>

}