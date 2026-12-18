package paagbi.wikidatatikMongora;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.BulkWriteOptions;
import com.mongodb.client.model.Indexes;
import com.mongodb.client.model.ReplaceOneModel;
import com.mongodb.client.model.ReplaceOptions;
import com.mongodb.client.model.WriteModel;
import org.bson.Document;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Marie Curie-rekin erlazionatuta dauden pertsonen datuak importatzen dituen programa
 */
public class WikidataMongoImporter {
    private static final String API_BASE =
            "https://www.wikidata.org/w/rest.php/wikibase/v1";
    private static final String USER_AGENT =
            "WikidataMongoJava/1.0 (educational project; https://www.wikidata.org/wiki/Wikidata:REST_API)";
    private static final int SEARCH_LIMIT = 40;
    private static final int BATCH_SIZE = 10;
    private static final int MAX_RETRIES = 4;
    private static final long REQUEST_PAUSE_MS = 150;

    private static final List<String> SEARCH_TERMS = List.of(
            "Marie Curie",
            "Pierre Curie",
            "radioactivity",
            "radium",
            "polonium",
            "chemist",
            "physicist",
            "Nobel Prize in Physics",
            "Nobel Prize in Chemistry",
            "Warsaw",
            "Sorbonne University",
            "X-ray",
            "women in science"
    );

    private static final HttpClient HTTP = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(20))
            .build();

    public static void main(String[] args) throws Exception {
        String mongoUri = env("MONGODB_URI", "mongodb://localhost:27017");
        String databaseName = env("MONGODB_DATABASE", "wikidata");
        String collectionName = env("MONGODB_COLLECTION", "wikidataDatuak");
        int maxItems = Integer.parseInt(env("WIKIDATA_MAX_ITEMS", "40"));

        if (maxItems < 1) {
            throw new IllegalArgumentException("WIKIDATA_MAX_ITEMS 0 baino handiagoa izan behar da.");
        }

        Map<String, Set<String>> candidates = findCandidates(maxItems);
        System.out.printf("Aurkitutako entitateak: %d. Datu osoak deskargatzen...%n",
                candidates.size());

        try (MongoClient mongo = MongoClients.create(mongoUri)) {
            MongoDatabase database = mongo.getDatabase(databaseName);
            MongoCollection<Document> collection = database.getCollection(collectionName);

            collection.createIndex(Indexes.ascending("metadata.searchTerms"));
            collection.createIndex(Indexes.ascending("metadata.retrievedAt"));

            List<WriteModel<Document>> batch = new ArrayList<>();
            int saved = 0;
            int failed = 0;

            for (Map.Entry<String, Set<String>> candidate : candidates.entrySet()) {
                String qid = candidate.getKey();
                try {
                    Document entity = getJson(URI.create(
                            API_BASE + "/entities/items/" + qid));

                    Document metadata = new Document("source", "Wikidata REST API v1")
                            .append("retrievedAt", new Date())
                            .append("searchTerms", new ArrayList<>(candidate.getValue()));

                    Document mongoDocument = new Document("_id", qid)
                            .append("metadata", metadata)
                            .append("data", entity);

                    batch.add(new ReplaceOneModel<>(
                            new Document("_id", qid),
                            mongoDocument,
                            new ReplaceOptions().upsert(true)));

                    if (batch.size() >= BATCH_SIZE) {
                        collection.bulkWrite(batch, new BulkWriteOptions().ordered(false));
                        saved += batch.size();
                        batch.clear();
                        System.out.printf("Gordetako edo eguneratutako entitateak: %d%n", saved);
                    }
                } catch (IOException | RuntimeException e) {
                    failed++;
                    System.err.printf("Ezin izan da %s inportatu: %s%n", qid, e.getMessage());
                }
            }

            if (!batch.isEmpty()) {
                collection.bulkWrite(batch, new BulkWriteOptions().ordered(false));
                saved += batch.size();
            }

            System.out.printf("Prozesua amaitu da. Gordeta/eguneratuta: %d; huts egindakoak: %d.%n",
                    saved, failed);
        }
    }

    private static Map<String, Set<String>> findCandidates(int maxItems)
            throws IOException, InterruptedException {
        Map<String, Set<String>> candidates = new LinkedHashMap<>();
        candidates.put("Q7186", new LinkedHashSet<>(List.of("Marie Curie (Q7186)")));

        for (String term : SEARCH_TERMS) {
            if (candidates.size() >= maxItems) {
                break;
            }

            for (int offset = 0; ; offset += SEARCH_LIMIT) {
                String url = API_BASE + "/search/items?q="
                        + URLEncoder.encode(term, StandardCharsets.UTF_8)
                        + "&language=en&limit=" + SEARCH_LIMIT + "&offset=" + offset;

                Document response = getJson(URI.create(url));
                Object rawResults = response.get("results");
                if (!(rawResults instanceof List<?> results)) {
                    throw new IOException("Bilaketaren erantzunak ez du 'results' eremua.");
                }

                for (Object rawResult : results) {
                    if (!(rawResult instanceof Document result)) {
                        continue;
                    }
                    String id = result.getString("id");
                    if (id == null || !id.matches("Q[0-9]+")) {
                        continue;
                    }

                    if (candidates.containsKey(id)) {
                        candidates.get(id).add(term);
                    } else if (candidates.size() < maxItems) {
                        candidates.put(id, new LinkedHashSet<>(List.of(term)));
                    }
                }

                if (results.size() < SEARCH_LIMIT || candidates.size() >= maxItems) {
                    break;
                }
            }
        }
        return candidates;
    }

    private static Document getJson(URI uri) throws IOException, InterruptedException {
        for (int attempt = 1; attempt <= MAX_RETRIES; attempt++) {
            Thread.sleep(REQUEST_PAUSE_MS);

            HttpRequest request = HttpRequest.newBuilder(uri)
                    .timeout(Duration.ofSeconds(30))
                    .header("Accept", "application/json")
                    .header("User-Agent", USER_AGENT)
                    .GET()
                    .build();

            HttpResponse<String> response =
                    HTTP.send(request, HttpResponse.BodyHandlers.ofString());

            int status = response.statusCode();
            if (status >= 200 && status < 300) {
                return Document.parse(response.body());
            }

            if ((status == 429 || status >= 500) && attempt < MAX_RETRIES) {
                long waitMs = 1000L * (1L << (attempt - 1));
                String retryAfter = response.headers().firstValue("Retry-After").orElse(null);
                if (retryAfter != null) {
                    try {
                        waitMs = Math.max(waitMs, Long.parseLong(retryAfter) * 1000L);
                    } catch (NumberFormatException ignored) {
                        // Retry-After goiburua HTTP data gisa ere etor daiteke.
                    }
                }
                Thread.sleep(waitMs);
                continue;
            }

            throw new IOException("HTTP " + status + " errorea helbide hau kontsultatzean: " + uri);
        }
        throw new IOException("Saiakera guztiak agortu dira helbide honetarako: " + uri);
    }

    private static String env(String name, String defaultValue) {
        String value = System.getenv(name);
        return value == null || value.isBlank() ? defaultValue : value;
    }
}

