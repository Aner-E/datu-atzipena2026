package paagbi.hiru;

import java.util.Arrays;
import java.util.List;

import org.bson.Document;
import org.bson.conversions.Bson;

import com.mongodb.MongoException;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Accumulators;
import com.mongodb.client.model.Aggregates;
import com.mongodb.client.model.Filters;

public class OpariEmailekoSortu {
    private static final String URI = "mongodb://localhost:27017/";
    private static final String DATU_BASEA = "Gabonak";
    private static final String ITURBURU_BILDUMA = "eskatzaileak";
    private static final String HELBURU_BILDUMA = "opariakemaileko";

    public static void main(String[] args) {
        try (MongoClient mongoBezeroa = MongoClients.create(URI)) {
            MongoDatabase datuBasea = mongoBezeroa.getDatabase(DATU_BASEA);
            MongoCollection<Document> eskatzaileak = datuBasea
                    .getCollection(ITURBURU_BILDUMA);

            List<Bson> pipelinea = Arrays.asList(
                    Aggregates.unwind("$opariak"),
                    Aggregates.match(Filters.and(
                            Filters.exists("opariak.nori.izena", true),
                            Filters.exists("opariak.nori.adina", true))),
                    Aggregates.group(
                            new Document("izena", "$opariak.nori.izena")
                                    .append("adina", "$opariak.nori.adina"),
                            Accumulators.push("opariak", "$opariak.zer")),
                    Aggregates.project(new Document("_id", 0)
                            .append("izena", "$_id.izena")
                            .append("adina", "$_id.adina")
                            .append("opariak", 1)),
                    // $out-ek emaileen bilduma sortu edo aurreko emaitza berritzen du.
                    Aggregates.out(HELBURU_BILDUMA));

            eskatzaileak.aggregate(pipelinea).toCollection();

            long emaileKopurua = datuBasea.getCollection(HELBURU_BILDUMA).countDocuments();
            System.out.println("'" + HELBURU_BILDUMA
                    + "' bilduma sortu edo berritu da. Emaile kopurua: " + emaileKopurua);

        } catch (MongoException e) {
            System.out.println("MongoDB-ko eragiketak huts egin du: " + e.getMessage());
        }
    }
}