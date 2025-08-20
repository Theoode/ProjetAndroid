package fr.upjv.projetandroid;

import com.google.firebase.Timestamp;

// Cette classe est le modèle de données représentant un voyage
public class Voyage {
    private String nom;

    private String id;

    public void setId(String id) {
        this.id = id;
    }

    public String getId() {
        return id;
    }

    private Timestamp dateDebut;
    private double latitudeDepart;
    private double longitudeDepart;

    public Voyage() {}

    public String getNom() {
        return nom;
    }

    public Timestamp getDateDebut() {
        return dateDebut;
    }

    public double getLatitudeDepart() {
        return latitudeDepart;
    }

    public double getLongitudeDepart() {
        return longitudeDepart;
    }
}