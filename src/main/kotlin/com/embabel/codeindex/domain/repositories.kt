package com.embabel.codeindex.domain

import org.springframework.data.neo4j.repository.Neo4jRepository

interface IssueRepository : Neo4jRepository<Issue, Long>

interface RepositoryRepository : Neo4jRepository<Repository, Long>

interface OrganizationRepository : Neo4jRepository<Organization, String>
