package com.embabel.boogie.neo.ogm

import com.embabel.agent.rag.Chunk
import com.embabel.agent.rag.NamedEntityData
import com.embabel.agent.rag.SimpleNamedEntityData
import com.embabel.boogie.neo.common.LogicalQueryResolver
import com.embabel.common.core.types.SimilarityResult
import com.embabel.common.core.types.SimpleSimilaritySearchResult
import com.embabel.common.util.time
import org.neo4j.ogm.model.Result
import org.neo4j.ogm.session.Session
import org.neo4j.ogm.session.SessionFactory
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service

@Service
class OgmCypherSearch(
    private val sessionFactory: SessionFactory,
    private val queryResolver: LogicalQueryResolver,
) {

    private val ogmCypherSearchLogger = LoggerFactory.getLogger(OgmCypherSearch::class.java)

     fun queryForEntities(
        purpose: String,
        query: String,
        params: Map<String, *>,
        logger: Logger?,
    ): List<NamedEntityData> {
        val result = query(purpose, query, params, null, logger)
        return rowsToNamedEntityData(result)
    }

     fun entityDataSimilaritySearch(
        purpose: String,
        query: String,
        params: Map<String, *>,
        logger: Logger?,
    ): List<SimilarityResult<NamedEntityData>> {
        val result = query(purpose, query, params, null, logger)
        return rowsToSimilarityResult(result)
    }

      fun chunkSimilaritySearch(
        purpose: String,
        query: String,
        params: Map<String, *>,
        logger: Logger?,
    ): List<SimilarityResult<Chunk>> {
        val result = query(purpose, query, params, null, logger)
        return result.map { row ->
            SimpleSimilaritySearchResult(
                match = Chunk(
                    id = row["id"] as String,
                    text = row["text"] as String,
//                    metadata = mapOf("source" to (row["metadata_source"] as String)),
                ),
                score = row["score"] as Double,
            )
        }
    }


    private fun rowsToNamedEntityData(
        result: Result,
    ): List<SimpleNamedEntityData> = result.map { row ->
        SimpleNamedEntityData(
            id = row["id"] as String,
            name = row["name"] as String,
            description = row["description"] as String,
            labels = (row["labels"] as Array<String>).toSet(),
            properties = emptyMap(), // TODO: handle properties
        )
    }


    private fun rowsToSimilarityResult(
        result: Result,
    ): List<SimilarityResult<NamedEntityData>> = result.map { row ->
        SimpleSimilaritySearchResult(
            match = SimpleNamedEntityData(
                id = row["id"] as String,
                name = row["name"] as String,
                description = row["description"] as String,
                labels = (row["labels"] as Array<String>).toSet(),
                properties = emptyMap(), // TODO: handle properties
            ),
            score = row["score"] as Double,
        )
    }

    /**
     * Return an OGM result
     */
     fun query(
        purpose: String,
        query: String,
        params: Map<String, *>,
        session: Session?,
        logger: Logger?,
    ): Result {
         val loggerToUse = logger ?: ogmCypherSearchLogger
         val sessionToUse = session ?: sessionFactory.openSession()
         val cypher = if (query.contains(" ")) query else queryResolver.resolve(query)!!
         loggerToUse.info("Executing query for purpose {} with params {}\n{}", purpose, params, cypher)
         val (result, millis) = time {
             sessionToUse.query(
                 cypher,
                 params,
             )
         }
         loggerToUse.info("Query for purpose {} took {} ms", purpose, millis)
        return result
    }

}