package paagbi.bi;

import static com.mongodb.MongoClientSettings.getDefaultCodecRegistry;
import static org.bson.codecs.configuration.CodecRegistries.fromProviders;
import static org.bson.codecs.configuration.CodecRegistries.fromRegistries;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.bson.codecs.configuration.CodecProvider;
import org.bson.codecs.configuration.CodecRegistry;
import org.bson.codecs.pojo.PojoCodecProvider;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Updates;

public class KontsultakWIthPojo {
    public static void main(String[] args) {
        // Konexioa egiteko linka edo "uri" deklaratu
        String uri = "mongodb://localhost:27017/";

        // Pojo erabiltzeko behar dugun estantziak
        CodecProvider pojoCodecProvider = PojoCodecProvider.builder().automatic(true).build();
        CodecRegistry pojoCodecRegistry = fromRegistries(getDefaultCodecRegistry(), fromProviders(pojoCodecProvider));

        MongoClient mongoClient = MongoClients.create(uri);
        MongoDatabase database = mongoClient.getDatabase("Gabonak").withCodecRegistry(pojoCodecRegistry);
        MongoCollection<Umeak> collection = database.getCollection("Umeak", Umeak.class);

        // Umeak objetuak Sortu
        Umeak ume1 = new Umeak("Aner", Arrays.asList(new String[] { "Ordenagailurako sagu bat", "Teklatu berri bat" }));
        Umeak ume2 = new Umeak("Beñat",
                Arrays.asList(new String[] { "Pelikula bat ikusteko tiket bat", "Ilea edukitzea" }));
        Umeak ume3 = new Umeak("Unax", Arrays.asList(new String[] { "Pelota bat" }));

        // Insert egin
        collection.insertMany(Arrays.asList(ume1, ume2, ume3));

        // Update datubasea
        collection.updateOne(
                Filters.lte("Izena", "Ander"),
                Updates.addToSet("abizena", "esmeralda"));

        // Delete egin
        collection.deleteOne(Filters.eq("Izena", "Beñat"));

        // Return eta dokumentu guztiak erakutsi
        List<Umeak> ume = new ArrayList<>();
        collection.find().into(ume);
        for (Umeak objetu : ume) {
            System.out.println("Izena: " + objetu.getIzena());
            System.out.println("Eskatutako Opariak:");

            for (String opari : objetu.getOpariak()) {
                System.out.println("  - " + opari);
            }

            System.out.println();
        }
    }
}
