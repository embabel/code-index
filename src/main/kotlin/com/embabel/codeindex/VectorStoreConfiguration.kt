package com.embabel.codeindex

import com.embabel.common.ai.model.AutoModelSelectionCriteria
import com.embabel.common.ai.model.ModelProvider
import org.neo4j.driver.GraphDatabase.driver
import org.springframework.ai.vectorstore.VectorStore
import org.springframework.ai.vectorstore.neo4j.Neo4jVectorStore
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration
class VectorStoreConfiguration(
    private val driver: org.neo4j.driver.Driver,
    private val modelProvider: ModelProvider,
) {

    @Bean
    fun neoVectorStore(): VectorStore {
        val embeddingService = modelProvider.getEmbeddingService(AutoModelSelectionCriteria)
        return Neo4jVectorStore.builder(
              driver,
             embeddingService.model,
        ).indexName("codeindex")
            .initializeSchema(true)
            .build()
    }
}