MATCH (n:Issue)
  WHERE $state = 'ALL' OR n.state = $state
WITH collect(n) as allNodes
CALL apoc.cypher.parallel(
"WITH $item as seedNode
 CALL db.index.vector.queryNodes($vectorIndex, $k, seedNode.embedding)
 YIELD node AS m, score
 WHERE m <> seedNode AND score > $similarityThreshold
   AND ($state = 'ALL' OR m.state = $state)
   AND id(seedNode) < id(m)
 RETURN seedNode as anchorNode,
        collect({match: m, score: score}) as similarIssues",
{
  item: allNodes,
  k: $k,
  similarityThreshold: $similarityThreshold,
  state: $state,
  vectorIndex: $vectorIndex
},
"item"
) YIELD value
  WHERE size(value.similarIssues) > 0
RETURN value.anchorNode as anchor,
       value.similarIssues as similarIssues,
       size(value.similarIssues) as similarCount
  ORDER BY similarCount DESC