package fr.upjv.projetandroid;

import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Location;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import android.Manifest;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.firebase.Timestamp;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.Date;
import java.util.HashMap;
import java.util.Map;

public class AjouterPoint extends AppCompatActivity {

    private static final int REQUEST_LOCATION_PERMISSION = 1;

    private FusedLocationProviderClient fusedLocationClient;
    private Handler handler;
    private Runnable autoAjoutRunnable;
    private long frequenceAjoutMs = 10 * 60 * 1000; // 10 min par défaut
    private boolean modeAutomatique = false;
    private String idVoyage;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.layout_activity_ajouter_point);

        BottomNavigationView navView = findViewById(R.id.bottom_navigation);
        MenuNavigation.setupNavigation(this, navView, R.id.nav_current);


        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);

        Intent intent = getIntent();
        String mode = intent.getStringExtra("mode");
        idVoyage = intent.getStringExtra("voyageId");
        int periode = intent.getIntExtra("periode", 0);

        modeAutomatique = "Automatique".equalsIgnoreCase(mode);

        if (modeAutomatique && periode > 0) {
            frequenceAjoutMs = periode * 60 * 1000L; // en ms
        }

        Button boutonAjout = findViewById(R.id.btnAjouterPoint);
        boutonAjout.setOnClickListener(v -> {
            if (!modeAutomatique) {
                verifierVoyageEnCours(this::demanderPermissionEtAjouterPoint);
            }
        });

        if (modeAutomatique) {
            verifierVoyageEnCours(this::demanderPermissionEtDemarrerAuto);
        }
    }

    private void demanderPermissionEtAjouterPoint() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, REQUEST_LOCATION_PERMISSION);
        } else {
            ajouterPointManuellement();
        }
    }

    private void demanderPermissionEtDemarrerAuto() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, REQUEST_LOCATION_PERMISSION);
        } else {
            demarrerAjoutAutomatique();
        }
    }

    private void ajouterPointManuellement() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED
                && ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            return;
        }
        fusedLocationClient.getLastLocation()
                .addOnSuccessListener(this, location -> {
                    if (location != null) {
                        enregistrerPoint(location);
                    } else {
                        Toast.makeText(this, "Position non disponible", Toast.LENGTH_SHORT).show();
                    }
                })
                .addOnFailureListener(e -> Toast.makeText(this, "Erreur localisation : " + e.getMessage(), Toast.LENGTH_SHORT).show());
    }

    private void enregistrerPoint(Location location) {
        if (idVoyage == null || idVoyage.isEmpty()) {
            Toast.makeText(this, "Erreur : aucun voyage en cours", Toast.LENGTH_SHORT).show();
            return;
        }

        double latitude = location.getLatitude();
        double longitude = location.getLongitude();
        Date date = new Date();

        Toast.makeText(this, "Point ajouté : " + latitude + " / " + longitude, Toast.LENGTH_SHORT).show();

        FirebaseFirestore db = FirebaseFirestore.getInstance();

        Map<String, Object> point = new HashMap<>();
        point.put("date", new Timestamp(date));
        point.put("latitude", latitude);
        point.put("longitude", longitude);

        db.collection("voyages")
                .document(idVoyage)
                .collection("points")
                .add(point)
                .addOnSuccessListener(documentReference -> Log.d("Firestore", "Point ajouté avec succès !"))
                .addOnFailureListener(e -> Log.e("Firestore", "Erreur ajout point : ", e));
    }

    private void demarrerAjoutAutomatique() {
        handler = new Handler(Looper.getMainLooper());

        autoAjoutRunnable = new Runnable() {
            @Override
            public void run() {
                ajouterPointManuellement();
                handler.postDelayed(this, frequenceAjoutMs);
            }
        };

        handler.post(autoAjoutRunnable);
    }

    private void arreterAjoutAutomatique() {
        if (handler != null && autoAjoutRunnable != null) {
            handler.removeCallbacks(autoAjoutRunnable);
        }
    }

    public void onClickArreterVoyage(View view) {
        arreterAjoutAutomatique();

        if (idVoyage == null || idVoyage.isEmpty()) {
            Toast.makeText(this, "Erreur : aucun voyage actif", Toast.LENGTH_SHORT).show();
            return;
        }

        FirebaseFirestore db = FirebaseFirestore.getInstance();
        db.collection("voyages")
                .document(idVoyage)
                .update("statut", 1)
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(this, "Voyage terminé avec succès", Toast.LENGTH_SHORT).show();
                    finish();
                })
                .addOnFailureListener(e -> {
                    Log.e("Firestore", "Erreur lors de la mise à jour du statut : ", e);
                    Toast.makeText(this, "Erreur lors de l'arrêt du voyage", Toast.LENGTH_SHORT).show();
                });
    }

    @Override
    public void onRequestPermissionsResult(int requestCode,
                                           @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_LOCATION_PERMISSION) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                if (modeAutomatique) {
                    demarrerAjoutAutomatique();
                } else {
                    ajouterPointManuellement();
                }
            } else {
                Toast.makeText(this, "Permission de localisation refusée", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void verifierVoyageEnCours(Runnable onSuccess) {
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        db.collection("voyages")
                .whereEqualTo("statut", 0)
                .get()
                .addOnSuccessListener(query -> {
                    if (!query.isEmpty()) {
                        onSuccess.run();
                    } else {
                        // Pas de voyage en cours, on affiche un toast en haut
                        Toast toast = Toast.makeText(this,
                                "Aucun voyage en cours. Veuillez commencer un voyage avant d'ajouter un point.",
                                Toast.LENGTH_LONG);
                        toast.setGravity(Gravity.TOP | Gravity.CENTER_HORIZONTAL, 0, 100);
                        toast.show();
                    }
                })
                .addOnFailureListener(e -> Toast.makeText(this,
                        "Erreur lors de la vérification du voyage : " + e.getMessage(),
                        Toast.LENGTH_SHORT).show());
    }
}
