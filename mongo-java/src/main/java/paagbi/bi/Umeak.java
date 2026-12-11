package paagbi.bi;

import java.util.List;

public class Umeak {
    private String Izena;
    private List<String> Opariak;

    public Umeak(){

    }

    public Umeak(String iz, List<String> Opari){
        this.Izena = iz;
        this.Opariak = Opari;
    }

    public String getIzena(){
        return Izena;
    }

    public void setIzena(String iz){
        this.Izena = iz;
    }

    public List<String> getOpariak(){
        return Opariak;
    }

    public void setOpariak(List<String> Opari){
        this.Opariak = Opari;
    }

    @Override 
    public String toString(){
        return "\nUmea {\nIzena: " + Izena + "\nEskatutako opariak: " + Opariak;
    }
}
