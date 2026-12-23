# word-search

![A Star Trek puzzle at the Medium level, eight of its twelve words found, each in its own colour; some run backwards](docs/puzzle.jpg)

Word Search page + API: pick a world (Star Trek, Star Wars, Marvel, the Arrowverse) and a level,
and get a word search whose words are that world's best-known names. Solve it on the page (drag
across a word, or tap its first letter and then its last), print it, or ask for the answers. Java
app (Spring Boot, port 8089). New 2026-12-14: in Forgejo, CI and cluster-build's composite build,
and under launchd on defiant (`net.blantz.word-search`) the same day; a container on `mini1` since 2026-12-17.

**Try it: [www.blantz.net/wordsearch](https://www.blantz.net/wordsearch/)**

![Choosing a puzzle: a world (Star Trek, Star Wars, Marvel, Arrowverse) and how hard](docs/choose.jpg)

## Where the words come from

Nothing is written by a model. The words are article titles from the RAG collection in Qdrant
(`documents`, the alias of `documents_v4`, filled by ingest-watcher):

1. **The biggest articles** (app-commons' `Library.biggestArticles`): a facet on `path` among one
   `source`'s chunks gives the articles with the most chunks, biggest first. A long article is a
   well-known subject, so the order is "best known first". About 0.1 s.
2. **Titles into words** (`Titles`): the file name without its extension, a `_Legends` ending or
   an `(Earth-616)` bracket; no lists, timelines, episodes, films or books, no digits, at most
   three parts and 4 to 14 letters. "Deanna Troi" is shown in the list and lies in the grid as
   `DEANNATROI`.
3. **No real people or episodes** (`Library.firstChunks`): an article whose first chunk has
   one of `word-search.real-world-markers` (`birthday:`, `Original airdate`, ...) is left out.
   This is the slow question: `chunk_index` has no payload index, so Qdrant reads every chunk of
   the articles asked about (1 to 15 s per topic, more on a cold NAS).
4. **Never words** (`word-search.skip`): a short list of making-of articles by title.

`WordLists` keeps each topic's list for `word-search.cache-hours` (24). Every list is fetched
behind the scenes as the app starts (`word-search.warm-up`); once a list exists it is always
answered at once, and an old one is fetched anew behind the scenes. Only a topic with no list yet
makes its first caller wait.

A new topic is four lines in `application.properties` (`word-search.topics[n].id`, `label`,
`emoji` as `\u` escapes, `source`): any `source` of the collection works, though only the wikis
have titles that make good words.

## The puzzle

`PuzzleMaker.make(topic, level, seed, words)` is plain code with a seeded `java.util.Random`: the
same topic, level and seed give the same puzzle for as long as the topic's word list stays the
same, so a puzzle's address (`?topic=star-trek&level=hard&seed=5`) can be shared or printed again.

| Level | Grid | Words | They run | Between the words | Drawn from the topic's best-known |
|---|---|---|---|---|---|
| Easy | 10 × 10 | 8 | across, down | letters of any kind but Q, X and Z | 60 |
| Medium | 13 × 13 | 12 | all eight ways, backwards too | the hidden words' own letters | 150 |
| Hard | 16 × 16 | 18 | all eight ways | the same, and 8 false starts: the first 3 or 4 letters of hidden words, going nowhere | 300 |

A word that is part of another hidden word (`BORG` in `BORGHISTORY`) is left out, and so is one
that finds no room after 200 tries. Filling a grid with its words' own letters makes every square
look like part of an answer; it can by chance spell a short word a second time, and the page takes
a word wherever it is found.

## API

| Request | Answer |
|---|---|
| `GET /api/choices` | `{topics: [{id, label, emoji}], levels: [{id, label, size, words, hint}]}` |
| `GET /api/puzzle?topic=&level=[&seed=]` | `{topic, level, seed, size, rows: ["NELHL..."], words: [{label, letters, row, col, rowStep, colStep}]}`; 404 `{error}` for an unknown topic or level; 503 `{error}` when Qdrant can't be asked and no list is kept, or the topic has fewer than 4 words |

The page uses relative paths (`api()` in `frontend/src/app.js`), so it also works under a path of
a reverse proxy.

## Settings

`application.properties` imports `~/ai-env/cluster/cluster.properties` (`cluster.qdrant.rest-url`;
`cluster.word-search.port` if it is ever added) and `~/.config/ai-secrets/` (`qdrant.api-key`).
The rest is `word-search.*`, each explained in the file.

## Build and run

```bash
./gradlew check       # Spotless, PMD, Error Prone, tests, JaCoCo and vitest 95% gates
./gradlew bootJar && java -jar build/libs/word-search-1.0.0.jar    # http://localhost:8089
cd frontend && npm run dev                                          # the page alone, on :5178
```

A container on `mini1` since 2026-12-17 (cluster-build#56): `cluster-build/ops/container-deploy.sh word-search` checks, builds the image if it isn't in the registry, starts it and smoke-tests it (`smoke.sh word-search`); `--rollback` goes back one image, `--list` shows them. The stack is `cluster-build/ops/containers/mini1/word-search/compose.yml`. The original on defiant is stopped; its `deploy.sh`, `restart.sh` and `deploy/` plist stay only until the week-later clean-up, and `deploy.sh` no longer works.

## Not done

- A topic of your own words ("Klingons"): that needs the query embedded with the collection's
  model (rag-common's `QdrantSearcher`) and a search grouped by article.
- A payload index on `chunk_index` would make step 3 fast; it is a change to the shared
  collection, so it was left alone.

## Licence

This project is licensed under the GNU General Public License, version 3 or later (GPL-3.0-or-later). See [LICENSE](LICENSE).
