package paagbi.hiru;

import static com.mongodb.MongoClientSettings.getDefaultCodecRegistry;
import static org.bson.codecs.configuration.CodecRegistries.fromProviders;
import static org.bson.codecs.configuration.CodecRegistries.fromRegistries;

import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

import org.bson.codecs.configuration.CodecProvider;
import org.bson.codecs.configuration.CodecRegistry;
import org.bson.codecs.pojo.PojoCodecProvider;

import com.mongodb.MongoException;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Sorts;
import com.mongodb.client.model.Updates;

public class Menua {
    private static final String URI = "mongodb://localhost:27017/";
    private static final String DATU_BASEA = "Gabonak";
    private static final String BILDUMA = "Eskatzaileak";

    public static void main(String[] args) {
        CodecProvider pojoCodecHornitzailea = PojoCodecProvider.builder()
                .automatic(true)
                .build();
        CodecRegistry codecErregistroa = fromRegistries(
                getDefaultCodecRegistry(),
                fromProviders(pojoCodecHornitzailea));

        try (MongoClient mongoBezeroa = MongoClients.create(URI);
                Scanner scanner = new Scanner(System.in)) {

            MongoDatabase datuBasea = mongoBezeroa.getDatabase(DATU_BASEA)
                    .withCodecRegistry(codecErregistroa);
            MongoCollection<Eskatzailea> eskatzaileak = datuBasea
                    .getCollection(BILDUMA, Eskatzailea.class);

            int aukera;
            do {
                menuaErakutsi();
                aukera = zenbakiaIrakurri(scanner, "Aukeratu aukera bat: ");

                switch (aukera) {
                    case 1:
                        eskatzaileaSortu(eskatzaileak, scanner);
                        break;
                    case 2:
                        eskatzaileakIrakurri(eskatzaileak);
                        break;
                    case 3:
                        eskatzaileaEguneratu(eskatzaileak, scanner);
                        break;
                    case 4:
                        eskatzaileaEzabatu(eskatzaileak, scanner);
                        break;
                    case 0:
                        System.out.println("Programa amaitu da.");
                        break;
                    default:
                        System.out.println("Aukera hori ez da baliozkoa.");
                }
            } while (aukera != 0);

        } catch (MongoException e) {
            System.out.println("MongoDB-ra konektatzean edo eragiketa egitean errorea gertatu da: "
                    + e.getMessage());
        }
    }

    private static void menuaErakutsi() {
        System.out.println();
        System.out.println("===== ESKATZAILEAK Menu =====");
        System.out.println("1. Eskatzaile bat sortu");
        System.out.println("2. Eskatzaile guztiak irakurri");
        System.out.println("3. Eskatzaile baten izena eguneratu");
        System.out.println("4. Eskatzaile bat ezabatu");
        System.out.println("0. Irten");
    }

    private static void eskatzaileaSortu(
            MongoCollection<Eskatzailea> bilduma, Scanner scanner) {
        System.out.print("Eskatzailearen izena: ");
        String izena = scanner.nextLine().trim();

        int opariKopurua = zenbakiaIrakurri(scanner, "Zenbat opari sartu nahi dituzu? ");
        while (opariKopurua < 0) {
            System.out.println("Kopuruak ezin du negatiboa izan.");
            opariKopurua = zenbakiaIrakurri(scanner, "Zenbat opari sartu nahi dituzu? ");
        }

        List<Oparia> opariak = new ArrayList<>();
        for (int i = 0; i < opariKopurua; i++) {
            System.out.println();
            System.out.println((i + 1) + ". opariaren datuak:");

            System.out.print("Opariaren deskribapena (zer): ");
            String zer = scanner.nextLine().trim();

            int lehentasuna = zenbakiaIrakurri(scanner, "Lehentasuna: ");

            System.out.print("Nori (emailearen izena): ");
            String emaileIzena = scanner.nextLine().trim();

            int emaileAdina = zenbakiaIrakurri(scanner, "Emailearen adina: ");

            Emailea emailea = new Emailea(emaileIzena, emaileAdina);
            opariak.add(new Oparia(zer, lehentasuna, emailea));
        }

        bilduma.insertOne(new Eskatzailea(izena, opariak));
        System.out.println("Eskatzailea gorde da.");
    }

    private static void eskatzaileakIrakurri(MongoCollection<Eskatzailea> bilduma) {
        boolean aurkitua = false;

        for (Eskatzailea eskatzailea : bilduma.find().sort(Sorts.ascending("izena"))) {
            aurkitua = true;
            System.out.println();
            System.out.println("Eskatzailea: " + eskatzailea.getIzena());

            List<Oparia> opariak = eskatzailea.getOpariak();
            if (opariak == null || opariak.isEmpty()) {
                System.out.println("  Ez du oparirik eskatu.");
                continue;
            }

            for (Oparia oparia : opariak) {
                Emailea emailea = oparia.getNori();
                String emaileTestua = emailea == null
                        ? "emailea zehaztu gabe"
                        : emailea.getIzena() + " (" + emailea.getAdina() + " urte)";
                System.out.printf(
                        "  - %s (lehentasuna: %d; nori: %s)%n",
                        oparia.getZer(),
                        oparia.getLehentasuna(),
                        emaileTestua);
            }
        }

        if (!aurkitua) {
            System.out.println("Ez dago eskatzaile-dokumenturik bilduman.");
        }
    }

    private static void eskatzaileaEguneratu(
            MongoCollection<Eskatzailea> bilduma, Scanner scanner) {
        System.out.print("Eguneratu nahi duzun eskatzailearen egungo izena: ");
        String egungoIzena = scanner.nextLine().trim();

        System.out.print("Izen berria: ");
        String izenBerria = scanner.nextLine().trim();

        var emaitza = bilduma.updateOne(
                Filters.eq("izena", egungoIzena),
                Updates.set("izena", izenBerria));

        if (emaitza.getMatchedCount() == 0) {
            System.out.println("Ez da izen hori duen eskatzailearik aurkitu.");
        } else if (emaitza.getModifiedCount() == 0) {
            System.out.println("Dokumentua aurkitu da, baina izena lehendik ere berdina zen.");
        } else {
            System.out.println("Eskatzailearen izena eguneratu da.");
        }
    }

    private static void eskatzaileaEzabatu(
            MongoCollection<Eskatzailea> bilduma, Scanner scanner) {
        System.out.print("Ezabatu nahi duzun eskatzailearen izena: ");
        String izena = scanner.nextLine().trim();

        var emaitza = bilduma.deleteOne(Filters.eq("izena", izena));
        if (emaitza.getDeletedCount() == 0) {
            System.out.println("Ez da izen hori duen eskatzailearik aurkitu.");
        } else {
            System.out.println("Eskatzailearen dokumentu bat ezabatu da.");
        }
    }

    private static int zenbakiaIrakurri(Scanner scanner, String mezua) {
        while (true) {
            System.out.print(mezua);
            String sarrera = scanner.nextLine().trim();
            try {
                return Integer.parseInt(sarrera);
            } catch (NumberFormatException e) {
                System.out.println("Sartu zenbaki oso baliodun bat.");
            }
        }
    }
}