CREATE VECTOR INDEX issue_embeddings
FOR (n:Issue)
ON (n.embedding)
OPTIONS {indexConfig: {
`vector.dimensions`: 384,
`vector.similarity_function`: 'cosine'
}};

CREATE FULLTEXT INDEX issue_fulltext FOR (n:Issue) ON EACH [n.title, n.body];
