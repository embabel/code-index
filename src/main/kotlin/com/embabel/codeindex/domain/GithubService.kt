package com.embabel.codeindex.domain

import com.embabel.codeindex.GitHubReader
import org.kohsuke.github.GHIssue
import org.springframework.data.neo4j.repository.Neo4jRepository
import org.springframework.stereotype.Service

interface IssueRepository: Neo4jRepository< Issue, Long>

interface RepositoryRepository: Neo4jRepository<Repository, Long>

interface OrganizationRepository: Neo4jRepository<Organization, String>

@Service
class GithubService(
    private val gitHubReader: GitHubReader,
    private val issueRepository: IssueRepository,
    private val repositoryRepository: RepositoryRepository,
    private val organizationRepository: OrganizationRepository,
) {
    private fun findOrSaveOrganization(name: String): Organization {
        return organizationRepository.findById(name).orElse (run {
            val gho = gitHubReader.github.getOrganization(name)
            val newOrganization = Organization(
                name = gho.login,
            )
            organizationRepository.save(newOrganization)
        })
    }

        private fun findOrSaveRepository(id: Long): Repository {
        return repositoryRepository.findById(id).orElse(run {
            val ghr = gitHubReader.github.getRepositoryById(id)
            val owner = findOrSaveOrganization(ghr.owner.name)
            val newRepository = Repository(
                id = ghr.id,
                name = ghr.name,
                owner = owner
            )
            repositoryRepository.save(newRepository)
        })
    }

    fun saveIssue(issue: GHIssue): Issue {
       val repository: Repository = findOrSaveRepository(issue.repository.id)
        val newIssue = Issue(
            id = issue.id,
            title = issue.title,
            number = issue.number,
            repository = repository,
            )
        return issueRepository.save(newIssue)
    }
}