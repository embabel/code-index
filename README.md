![Build](https://github.com/embabel/embabel-agent/actions/workflows/maven.yml/badge.svg)

![Kotlin](https://img.shields.io/badge/kotlin-%237F52FF.svg?style=for-the-badge&logo=kotlin&logoColor=white)
![Java](https://img.shields.io/badge/java-%23ED8B00.svg?style=for-the-badge&logo=openjdk&logoColor=white)
![Spring](https://img.shields.io/badge/spring-%236DB33F.svg?style=for-the-badge&logo=spring&logoColor=white)
![Apache Tomcat](https://img.shields.io/badge/apache%20tomcat-%23F8DC75.svg?style=for-the-badge&logo=apache-tomcat&logoColor=black)
![Apache Maven](https://img.shields.io/badge/Apache%20Maven-C71A36?style=for-the-badge&logo=Apache%20Maven&logoColor=white)
![ChatGPT](https://img.shields.io/badge/chatGPT-74aa9c?style=for-the-badge&logo=openai&logoColor=white)
![JSON](https://img.shields.io/badge/JSON-000?logo=json&logoColor=fff)
![GitHub Actions](https://img.shields.io/badge/github%20actions-%232671E5.svg?style=for-the-badge&logo=githubactions&logoColor=white)
![Docker](https://img.shields.io/badge/docker-%230db7ed.svg?style=for-the-badge&logo=docker&logoColor=white)
![IntelliJ IDEA](https://img.shields.io/badge/IntelliJIDEA-000000.svg?style=for-the-badge&logo=intellij-idea&logoColor=white)
![Neo4j](https://img.shields.io/badge/Neo4j-008CC1?style=for-the-badge&logo=neo4j&logoColor=white)

<img align="left" src="https://github.com/embabel/embabel-agent/blob/main/embabel-agent-api/images/315px-Meister_der_Weltenchronik_001.jpg?raw=true" width="180">

&nbsp;&nbsp;&nbsp;&nbsp;

&nbsp;&nbsp;&nbsp;&nbsp;

# Embabel Issue Manager Demo

Issue manager agent demonstrating the Embabel agent framework.

Shows:
- Integration with GitHub
- Domain modeling
- Neo4j OGM for graph-based data management and vector searching
- Simple agent flow integrating different data sources

## Features

### IssueManagerAgent

The `IssueManagerAgent` is a GitHub issue management system that demonstrates Embabel's capabilities:

- **Intelligent Issue Matching**: Transforms natural language queries into vector embeddings and uses Neo4j's vector search to find semantically relevant GitHub issues
- **Automated Issue Research**: Conducts web searches via the integrated `BraveWebSearchService` to gather comprehensive background information on issues
- **Developer Assignment**: Intelligently matches issues to developers based on skills and expertise using LLM-powered reasoning
- **Parallel Processing**: Efficiently processes multiple issues concurrently with configurable concurrency limits
- **Multi-model Orchestration**: Uses different LLM models for different tasks (query generation vs. issue research) based on their strengths

### Neo4j OGM Integration

Embabel leverages Neo4j's Object Graph Mapping (OGM) for powerful graph-based data management:

- **Vector Search Capabilities**: Utilizes Neo4j's vector index for high-performance semantic similarity matching
- **Graph Domain Modeling**: Maps domain objects like `Issue`, `Repository`, and `Organization` to Neo4j nodes with proper relationships
- **Transactional Operations**: Ensures data consistency with Spring-managed transactions
- **Cypher Query Language**: Performs advanced vector similarity searches using Cypher queries

```kotlin
// Example of vector search in Neo4j from IssueIndexer.kt
val query = """
    CALL db.index.vector.queryNodes('issue_embeddings', $k, $queryVector) 
    YIELD node AS m, score 
    WHERE ($state = 'ALL' OR m.state = $state) AND score > $similarityThreshold
    RETURN m AS match, score
    ORDER BY score DESC
"""
```

### Vector Embeddings for Semantic Search

- **LLM-Powered Embeddings**: Issues are embedded into vector space using embedding models
- **Semantic Similarity**: Searches performed using cosine similarity in Neo4j's vector index
- **Configurable Parameters**: Adjustable similarity threshold, result count, and issue state filtering
- **Persistent Storage**: Embeddings stored directly with issue data in Neo4j for efficient retrieval

```kotlin
// Example from Issue.kt showing Neo4j OGM entity with vector embedding
@NodeEntity
data class Issue(
    @Id
    val id: Long,
    val title: String,
    val body: String?,
    val number: Int,
    override val embedding: Embedding? = null,
    @Relationship(type="BELONGS_TO", direction = Relationship.Direction.OUTGOING)
    val repository: Repository?,
    val state: GHIssueState,
) : Embedded
```

## Getting Started

Run the shell script to start Embabel under Spring Shell:

```bash
cd scripts
./shell.sh
```

### Example Agents

#### WriteAndReviewAgent (for reference)
Uses one LLM with a high temperature and creative persona to write a story based on your input,
then another LLM with a low temperature and different persona to review the story.

```
x "Tell me a story about...[your topic]"
```

#### IssueManagerAgent
Manages GitHub issues with intelligent search, research, and developer assignment.

```kotlin
// Example of how IssueManagerAgent processes issues
@Action
fun processIssues(issues: ResearchedIssues, context: OperationContext): IssueActionSummary {
    val actionList = issues.issues.filter { it.difficultyOfSolving < 5 }
    val summary = context.promptRunner(LlmOptions.fromModel(config.summaryModel))
        .generateText("""
            Summarize the following issues that are easy to solve:
            ${actionList.joinToString("\n") { "${it.issue.title} (${it.issue.number}) - Difficulty: ${it.difficultyOfSolving}" }}
        """.trimIndent())
    val allDevs = developerRepository.findAll()
    val assignedIssues = context.parallelMap(actionList, maxConcurrency = 5) { issue ->
        val developerChoice = findAppropriateDeveloper(issue.issue, context.promptRunner(LlmOptions.fromModel(config.summaryModel)), allDevs)
        if (developerChoice != null) {
            issue.assignToDeveloper(developerChoice.developer)
        }
        AssignedIssue(issue, developerChoice)
    }

    return IssueActionSummary(
        text = summary,
        issuesToAction = assignedIssues,
    )
}
```

Run these commands in the shell to interact with the agents:

- `devs`: Create all sample developers. _Do this once only._
- `index`: Create all sample issues.
- `search`: Search for issues using natural language queries.
- `cluster`: Find similar issues

## Architecture

Embabel integrates with Neo4j using Spring Data Neo4j and Neo4j OGM, providing:

- **Transactional Operations**: Ensures data consistency across complex operations
- **Vector Indexing**: Enables high-performance semantic search capabilities
- **Graph-based Relationship Management**: Maintains complex relationships between entities
- **Efficient Query Execution**: Leverages Cypher for optimized graph queries
- **Agent Orchestration**: Coordinates multiple specialized agents with different capabilities

## What is Embabel?

Embabel is an advanced AI agent orchestration framework for Kotlin and Java applications that:

- Simplifies the creation and management of AI agents with a declarative approach
- Provides tools for integrating multiple LLM models with different strengths
- Offers built-in support for vector databases and semantic search
- Enables parallel processing of complex workflows
- Integrates seamlessly with Spring Boot and other JVM frameworks

