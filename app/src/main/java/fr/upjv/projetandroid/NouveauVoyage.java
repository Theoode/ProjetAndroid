package fr.upjv.projetandroid;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Location;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class NouveauVoyage extends AppCompatActivity {
    private static final int LOCATION_PERMISSION_REQUEST = 1001;
    private FusedLocationProviderClient fusedLocationClient;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        /// déclarations
        setContentView(R.layout.layout_activity_nouveau_voyage);
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);
        BottomNavigationView navView = findViewById(R.id.bottom_navigation);
        MenuNavigation.setupNavigation(this, navView, R.id.nav_new);
        Spinner spinnerMode = findViewById(R.id.spinnerChoixMode);
        EditText editTextPeriode = findViewById(R.id.editTextPeriodicite);
        TextView textViewPeriodicite = findViewById(R.id.textViewPeriodicite);

        ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(
                this,
                R.array.mode_options,
                android.R.layout.simple_spinner_item
        );

        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerMode.setAdapter(adapter);
        spinnerMode.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                boolean isAuto = "Automatique".equalsIgnoreCase(parent.getItemAtPosition(position).toString());
                int visibility = isAuto ? View.VISIBLE : View.GONE;
                textViewPeriodicite.setVisibility(visibility);
                editTextPeriode.setVisibility(visibility);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });
    }

    public void demarrerVoyageOnclick(View view) {

        /// déclarations
        EditText editTextNomVoyage = findViewById(R.id.EditTextNomVoyage);
        Spinner spinnerMode = findViewById(R.id.spinnerChoixMode);
        EditText editTextPeriode = findViewById(R.id.editTextPeriodicite);
        final String nomVoyage = editTextNomVoyage.getText().toString().trim();
        final String mode = spinnerMode.getSelectedItem().toString();
        int periode = 0;


        /// verification du champ voyage
        if (nomVoyage.isEmpty()) {
            showTopToast("Veuillez entrer un nom de voyage");
            return;
        }


        if ("Automatique".equalsIgnoreCase(mode)) {
            String periodeStr = editTextPeriode.getText().toString().trim();
            if (periodeStr.isEmpty()) {
                showTopToast("Veuillez entrer une période pour le mode automatique");
                return;
            }
            try {
                periode = Integer.parseInt(periodeStr);
                if (periode <= 0) {
                    showTopToast("La période doit être un entier positif");
                    return;
                }
            } catch (NumberFormatException e) {
                showTopToast("La période doit être un nombre valide");
                return;
            }
        }

        if (hasLocationPermission()) {
            getLocationAndSave(nomVoyage, mode, periode);
        } else {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, LOCATION_PERMISSION_REQUEST);
        }
    }


    ///  vérification des permissions de localisation
    private boolean hasLocationPermission() {
        return ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }

    private void getLocationAndSave(String nom, String mode, int periode) {
        if (!hasLocationPermission()) return;

        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED && ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            return;
        }
        fusedLocationClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
                .addOnSuccessListener(location -> {
                    if (location != null) {
                        enregistrerVoyage(nom, location, mode, periode);
                    } else {
                        showTopToast("Localisation indisponible");
                    }
                })
                .addOnFailureListener(e ->
                        showTopToast("Erreur GPS : " + e.getMessage()));
    }

    private void enregistrerVoyage(String nom, Location location, String mode, int periode) {
        Map<String, Object> voyageData = new HashMap<>();
        voyageData.put("nom", nom);
        voyageData.put("dateDebut", FieldValue.serverTimestamp());
        voyageData.put("latitudeDepart", location.getLatitude());
        voyageData.put("longitudeDepart", location.getLongitude());
        voyageData.put("statut", 0);
        voyageData.put("expediteur", IdExpediteur.getDeviceId(this));
        voyageData.put("mode", mode);
        if ("Automatique".equalsIgnoreCase(mode)) {
            voyageData.put("periode", periode);
        }

        FirebaseFirestore.getInstance()
                .collection("voyages")
                .add(voyageData)
                .addOnSuccessListener(docRef -> {
                    showTopToast("Voyage démarré");
                    Intent intent = new Intent(this, AjouterPoint.class);
                    intent.putExtra("voyageId", docRef.getId());
                    intent.putExtra("nomVoyage", nom);
                    intent.putExtra("mode", mode);
                    intent.putExtra("periode", periode);
                    startActivity(intent);
                    finish();
                })
                .addOnFailureListener(e ->
                        showTopToast("Erreur : " + e.getMessage()));
    }

    private void showTopToast(String message) {
        Toast toast = Toast.makeText(this, message, Toast.LENGTH_SHORT);
        toast.setGravity(Gravity.TOP | Gravity.CENTER_HORIZONTAL, 0, 150);
        toast.show();
    }


}
