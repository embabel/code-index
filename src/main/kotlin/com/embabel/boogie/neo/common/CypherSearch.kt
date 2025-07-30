package com.embabel.boogie.neo.common

import com.embabel.agent.rag.Chunk
import com.embabel.agent.rag.MappedEntity
import com.embabel.agent.rag.NamedEntityData
import com.embabel.common.core.types.SimilarityResult
import org.slf4j.Logger

/**
 * API-independent cypher searcher
 */
interface CypherSearch {

    /**
     * Query for all entities in the knowledge graph.
     * Includes both generic entities and mapped entities.
     */
    fun queryForEntities(
        purpose: String,
        query: String,
        params: Map<String, *> = emptyMap<String, String>(),
        logger: Logger? = null,
    ): List<NamedEntityData>

    fun queryForMappedEntities(
        purpose: String,
        query: String,
        params: Map<String, Any> = emptyMap(),
        logger: Logger? = null,
    ): List<MappedEntity>

    fun chunkSimilaritySearch(
        purpose: String,
        query: String,
        params: Map<String, *>,
        logger: Logger?,
    ): List<SimilarityResult<Chunk>>

    fun entityDataSimilaritySearch(
        purpose: String,
        query: String,
        params: Map<String, *> = emptyMap<String, String>(),
        logger: Logger? = null,
    ): List<SimilarityResult<NamedEntityData>>

    fun mappedEntitySimilaritySearch(
        purpose: String,
        query: String,
        params: Map<String, *>,
        logger: Logger?,
    ): List<SimilarityResult<out MappedEntity>>

}

