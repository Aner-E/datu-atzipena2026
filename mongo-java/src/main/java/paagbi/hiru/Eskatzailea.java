package paagbi.hiru;

import java.util.ArrayList;
import java.util.List;

import org.bson.codecs.pojo.annotations.BsonId;
import org.bson.types.ObjectId;

/**
 * eskatzaileak bildumako dokumentua.
 * Opari bakoitza objektu txertatu gisa gordetzen da.
 */
public class Eskatzailea {
    @BsonId
    private ObjectId id;
    private String izena;
    private List<Oparia> opariak = new ArrayList<>();

    public Eskatzailea() {
        // POJO codec-ak behar duen eraikitzaile hutsa.
    }

    public Eskatzailea(String izena, List<Oparia> opariak) {
        this.izena = izena;
        this.opariak = opariak;
    }

    public ObjectId getId() {
        return id;
    }

    public void setId(ObjectId id) {
        this.id = id;
    }

    public String getIzena() {
        return izena;
    }

    public void setIzena(String izena) {
        this.izena = izena;
    }

    public List<Oparia> getOpariak() {
        return opariak;
    }

    public void setOpariak(List<Oparia> opariak) {
        this.opariak = opariak;
    }

    @Override
    public String toString() {
        return "Eskatzailea{izena='" + izena + "', opariak=" + opariak + "}";
    }
}