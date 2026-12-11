package paagbi.hiru;

/**
 * Opari bat bidaliko duen emailea.
 */
public class Emailea {
    private String izena;
    private int adina;

    public Emailea() {
        // POJO codec-ak behar duen eraikitzaile hutsa.
    }

    public Emailea(String izena, int adina) {
        this.izena = izena;
        this.adina = adina;
    }

    public String getIzena() {
        return izena;
    }

    public void setIzena(String izena) {
        this.izena = izena;
    }

    public int getAdina() {
        return adina;
    }

    public void setAdina(int adina) {
        this.adina = adina;
    }

    @Override
    public String toString() {
        return "Emailea{izena='" + izena + "', adina=" + adina + "}";
    }
}