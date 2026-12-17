# 0024. Product search in Postgres

**Status:** Accepted, 17 December 2026

**Chosen:** the full-text search that Postgres has built in, with a GIN index. Such an index lists, for each word, the products that contain it.

**Also considered:** OpenSearch, a separate search engine. And `LIKE '%lamp%'`, which needs no setup.

**Why:** the Catalog already has its data in Postgres, so nothing has to be copied. With 20,000 products, a search took 4 to 11 ms on one laptop. `LIKE` with a `%` at the start cannot use a normal index, and it does not know that "lamps" and "lamp" are the same word.

**The price:** no help with typing mistakes, and only English. OpenSearch can do both, but then we have a second copy of every product, which can be late or wrong.

**When we look again:** if customers often search and find nothing, or if we sell in a second language.

How it works: [Catalog service](../architecture/catalog-service.md#search).
