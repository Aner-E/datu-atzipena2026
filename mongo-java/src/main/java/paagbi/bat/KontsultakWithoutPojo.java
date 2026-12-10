package paagbi.bat;

import java.util.Arrays;
import java.util.List;
import java.util.Scanner;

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
import com.mongodb.client.model.Projections;
import com.mongodb.client.model.Sorts;

public class KontsultakWithoutPojo {

    private static final String DATU_BASEA = "sample_mflix";

    public static void main(String[] args) {
        String uri = "mongodb+srv://user1:user1@cluster0.wcdu5.mongodb.net/";

        if (uri == null || uri.isBlank()) {
            System.out.println("Ez da MONGODB_URI ingurune-aldagaia aurkitu.");
            System.out.println("Konfiguratu MongoDB Atlasen konexio-katea eta berrabiarazi programa.");
            return;
        }

        try (MongoClient mongoClient = MongoClients.create(uri);
                Scanner scanner = new Scanner(System.in)) {

            MongoDatabase datuBasea = mongoClient.getDatabase(DATU_BASEA);
            MongoCollection<Document> filmak = datuBasea.getCollection("movies");
            MongoCollection<Document> iruzkinak = datuBasea.getCollection("comments");
            MongoCollection<Document> zinemaAretoak = datuBasea.getCollection("theaters");

            String aukera;
            do {
                System.out.println();
                System.out.println("===== FILMEN DATU-BASEA =====");
                System.out.println("1. Balorazio onena duten filmak");
                System.out.println("2. Genero bakoitzeko film ezagunena");
                System.out.println("3. Estreinaldiak hamarkadaka");
                System.out.println("4. Genero bakoitzeko ohiko iraupena");
                System.out.println("5. Film gehien dituzten zuzendariak");
                System.out.println("6. Aktoreen arteko lankidetza ohikoenak");
                System.out.println("7. Datu osatugabeak dituzten filmak");
                System.out.println("8. Iruzkinen kontagailuak alderatu");
                System.out.println("9. Iruzkinak hilabeteka");
                System.out.println("10. Kokapen batetik hurbilen dauden zinema-aretoak");
                System.out.println("0. Irten");
                System.out.print("Aukeratu aukera bat: ");
                aukera = scanner.nextLine().trim();

                switch (aukera) {
                    case "1":
                        balorazioOnenak(filmak);
                        break;
                    case "2":
                        generoBakoitzeko(filmak);
                        break;
                    case "3":
                        estreinaldiakHamarkadaka(filmak);
                        break;
                    case "4":
                        iraupenaGeneroarenArabera(filmak);
                        break;
                    case "5":
                        filmGehienZuzendariak(filmak);
                        break;
                    case "6":
                        aktoreLankidetza(filmak);
                        break;
                    case "7":
                        OsatugabeFilmak(filmak);
                        break;
                    case "8":
                        iruzkinKontagailua(filmak);
                        break;
                    case "9":
                        iruzkinakHilabeteka(iruzkinak);
                        break;
                    case "10":
                        HurbilenAretoa(zinemaAretoak, scanner);
                        break;
                    case "0":
                        System.out.println("Programa amaitu da.");
                        break;
                    default:
                        System.out.println("Aukera hori ez da baliozkoa.");
                        break;
                }
            } while (!aukera.equals("0"));

        } catch (MongoException e) {
            System.out.println("Ezin izan da MongoDB-ra konektatu. Egiaztatu konexio-katea eta Interneteko konexioa.");
        }
    }

    // *Puntuazio handiena duten filmak */
    private static void balorazioOnenak(MongoCollection<Document> filmak) {
        Bson iragazkia = Filters.and(
                Filters.exists("imdb.rating", true),
                Filters.gte("imdb.votes", 1000));

        Iterable<Document> emaitzak = filmak.find(iragazkia)
                .projection(Projections.fields(
                        Projections.include("title", "year", "imdb.rating", "imdb.votes"),
                        Projections.excludeId()))
                .sort(Sorts.orderBy(
                        Sorts.descending("imdb.rating"),
                        Sorts.descending("imdb.votes")))
                .limit(20);

        emaitzakInprimatu(emaitzak);
    }

    // *Boto gehien dituen filma genero bakoitzean*/
    private static void generoBakoitzeko(MongoCollection<Document> filmak) {
        List<Bson> pipeline = List.of(
                Aggregates.unwind("$genres"),
                Aggregates.sort(Sorts.descending("imdb.votes")),
                Aggregates.group("$genres",
                        Accumulators.first("filma", "$title"),
                        Accumulators.first("botoak", "$imdb.votes")),
                Aggregates.sort(Sorts.descending("botoak")));

        emaitzakInprimatu(filmak.aggregate(pipeline));
    }

    // *Zenbat film estreinatu ziren hamarkada bakoitzean*/
    private static void estreinaldiakHamarkadaka(MongoCollection<Document> filmak) {
        Document hamarkada = new Document("$multiply", Arrays.asList(
                new Document("$floor",
                        new Document("$divide", Arrays.asList("$year", 10))),
                10));

        List<Bson> pipeline = List.of(
                new Document("$match", new Document("year", new Document("$type", "number"))),
                new Document("$group", new Document("_id", hamarkada)
                        .append("filmKopurua", new Document("$sum", 1))),
                new Document("$sort", new Document("_id", 1)));

        emaitzakInprimatu(filmak.aggregate(pipeline));
    }

    // *Filmaren batez besteko iraupena genero bakoitzean*/
    private static void iraupenaGeneroarenArabera(MongoCollection<Document> filmak) {
        List<Bson> pipeline = List.of(
                Aggregates.unwind("$genres"),
                Aggregates.group("$genres",
                        Accumulators.avg("batezBestekoMinutuak", "$runtime")),
                Aggregates.sort(Sorts.descending("batezBestekoMinutuak")));

        emaitzakInprimatu(filmak.aggregate(pipeline));
    }

    // ** Film gehien dituzten 20 zuzendariak*/
    private static void filmGehienZuzendariak(MongoCollection<Document> filmak) {
        List<Bson> pipeline = List.of(
                Aggregates.unwind("$directors"),
                Aggregates.group("$directors",
                        Accumulators.sum("filmKopurua", 1)),
                Aggregates.sort(Sorts.descending("filmKopurua")),
                Aggregates.limit(20));

        emaitzakInprimatu(filmak.aggregate(pipeline));
    }

    // *Elkarrekin gutxienez bi filmetan agertzen diren aktore-bikoteak*/
    private static void aktoreLankidetza(MongoCollection<Document> filmak) {
        List<Bson> pipeline = List.of(
                new Document("$match", new Document("cast", new Document("$type", "array"))),
                new Document("$set", new Document("aktoreA", "$cast")
                        .append("aktoreB", "$cast")),
                new Document("$unwind", "$aktoreA"),
                new Document("$unwind", "$aktoreB"),
                new Document("$match", new Document("$expr",
                        new Document("$lt", Arrays.asList("$aktoreA", "$aktoreB")))),
                new Document("$group", new Document("_id",
                        new Document("aktorea1", "$aktoreA")
                                .append("aktorea2", "$aktoreB"))
                        .append("filmKopurua", new Document("$sum", 1))),
                new Document("$match", new Document("filmKopurua",
                        new Document("$gte", 2))),
                new Document("$sort", new Document("filmKopurua", -1)),
                new Document("$limit", 20));

        emaitzakInprimatu(filmak.aggregate(pipeline));
    }

    // *Estreinaldi-data, aktore-zerrenda edo sinopsia falta duten filmak*/
    private static void OsatugabeFilmak(MongoCollection<Document> filmak) {
        Bson iragazkia = Filters.or(
                Filters.exists("released", false),
                Filters.eq("released", null),
                Filters.exists("cast", false),
                Filters.eq("cast", null),
                Filters.size("cast", 0),
                Filters.exists("plot", false),
                Filters.eq("plot", null),
                Filters.eq("plot", ""));

        Iterable<Document> emaitzak = filmak.find(iragazkia)
                .projection(Projections.fields(
                        Projections.include("title", "released", "cast", "plot"),
                        Projections.excludeId()));

        emaitzakInprimatu(emaitzak);
    }

    // *comments bildumako iruzkinak zenbatu eta filmeko kontagailuarekin alderatu*/
    private static void iruzkinKontagailua(MongoCollection<Document> filmak) {
        List<Bson> pipeline = List.of(
                new Document("$lookup", new Document("from", "comments")
                        .append("localField", "_id")
                        .append("foreignField", "movie_id")
                        .append("as", "iruzkinak")),
                new Document("$project", new Document("_id", 0)
                        .append("title", 1)
                        .append("benetakoIruzkinak",
                                new Document("$size", "$iruzkinak"))
                        .append("gordetakoKontagailua",
                                new Document("$ifNull",
                                        Arrays.asList("$num_mflix_comments", 0)))));

        emaitzakInprimatu(filmak.aggregate(pipeline));
    }

    // *Hilabete bakoitzean argitaratutako iruzkin kopurua*/
    private static void iruzkinakHilabeteka(MongoCollection<Document> iruzkinak) {
        Document hilabetea = new Document("$dateToString",
                new Document("format", "%Y-%m").append("date", "$date"));

        List<Bson> pipeline = List.of(
                new Document("$match", new Document("date", new Document("$type", "date"))),
                new Document("$group", new Document("_id", hilabetea)
                        .append("iruzkinKopurua", new Document("$sum", 1))),
                new Document("$sort", new Document("_id", 1)));

        emaitzakInprimatu(iruzkinak.aggregate(pipeline));
    }

    // *Erabiltzaileak emandako koordenatuetatik hurbilen dauden 10 zinema-aretoak*/
    private static void HurbilenAretoa(
            MongoCollection<Document> zinemaAretoak, Scanner scanner) {

        System.out.println("Sartu kokapenaren koordenatuak (adibidez, Times Square: -73.9857, 40.7580).");
        double longitudea = zenbakiaIrakurri(scanner, "Longitudea: ");
        double latitudea = zenbakiaIrakurri(scanner, "Latitudea: ");

        Document puntua = new Document("type", "Point")
                .append("coordinates", Arrays.asList(longitudea, latitudea));
        Document near = new Document("$geometry", puntua)
                .append("$maxDistance", 10000);
        Bson iragazkia = new Document("location.geo", new Document("$near", near));

        Iterable<Document> emaitzak = zinemaAretoak.find(iragazkia)
                .projection(Projections.include("theaterId", "location"))
                .limit(10);

        emaitzakInprimatu(emaitzak);
    }

    private static double zenbakiaIrakurri(Scanner scanner, String mezua) {
        while (true) {
            System.out.print(mezua);
            String sarrera = scanner.nextLine().trim().replace(',', '.');
            try {
                return Double.parseDouble(sarrera);
            } catch (NumberFormatException e) {
                System.out.println("Sartu zenbaki baliodun bat.");
            }
        }
    }

    private static void emaitzakInprimatu(Iterable<Document> emaitzak) {
        boolean badagoEmaitzarik = false;

        for (Document dokumentua : emaitzak) {
            System.out.println(dokumentua.toJson());
            badagoEmaitzarik = true;
        }

        if (!badagoEmaitzarik) {
            System.out.println("Ez da emaitzarik aurkitu.");
        }
    }
}
