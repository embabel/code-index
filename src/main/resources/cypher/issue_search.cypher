CALL db.index.vector.queryNodes('issue_embeddings', $k, $queryVector)
YIELD node AS m, score
  WHERE ($state = 'ALL' OR m.state = $state) AND score > $similarityThreshold
RETURN m AS match, score
  ORDER BY score DESC