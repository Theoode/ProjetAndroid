package fr.upjv.projetandroid;

import android.content.Intent;
import android.os.Bundle;
import android.preference.PreferenceManager;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.FirebaseFirestore;

import org.osmdroid.views.overlay.Polyline;
import org.osmdroid.config.Configuration;
import org.osmdroid.util.BoundingBox;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;

import java.util.ArrayList;
import java.util.List;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;


public class DetailVoyage extends AppCompatActivity {

    private TextView titleText, dateText, modeText;
    private MapView mapView;

    private List<GeoPoint> geoPoints = new ArrayList<>();

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        Configuration.getInstance().load(getApplicationContext(),
                PreferenceManager.getDefaultSharedPreferences(getApplicationContext()));

        setContentView(R.layout.layout_detail_voyage);

        findViewById(R.id.buttonExportGPX).setOnClickListener(v -> {
            exportGPX(geoPoints, getIntent().getStringExtra("voyageNom"));
        });

        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("Détail du voyage");
        }

        String voyageId = getIntent().getStringExtra("voyageId");
        String nom = getIntent().getStringExtra("voyageNom");

        titleText = findViewById(R.id.detailTitle);
        dateText = findViewById(R.id.detailDate);
        mapView = findViewById(R.id.mapView);

        titleText.setText("Détails de : " + nom);

        mapView.setMultiTouchControls(true);

        FirebaseFirestore db = FirebaseFirestore.getInstance();

        db.collection("voyages").document(voyageId).get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        Timestamp dateDebut = documentSnapshot.getTimestamp("dateDebut");
                        String mode = documentSnapshot.getString("mode");

                        if (dateDebut != null)
                            dateText.setText("Date de début : " + dateDebut.toDate().toString());
                    }
                });

        db.collection("voyages").document(voyageId)
                .collection("points")
                .orderBy("date")
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    if (queryDocumentSnapshots.isEmpty()) {
                        Toast.makeText(this, "Aucun point trouvé pour ce voyage", Toast.LENGTH_SHORT).show();
                    } else {
                        geoPoints.clear();

                        queryDocumentSnapshots.forEach(doc -> {
                            Double lat = doc.getDouble("latitude");
                            Double lng = doc.getDouble("longitude");
                            Timestamp date = doc.getTimestamp("date");

                            if (lat != null && lng != null) {
                                GeoPoint point = new GeoPoint(lat, lng);
                                geoPoints.add(point);

                                Marker marker = new Marker(mapView);
                                marker.setPosition(point);
                                marker.setTitle(date != null ? date.toDate().toString() : "Point");
                                mapView.getOverlays().add(marker);
                            }
                        });

                        Polyline trajet = new Polyline();
                        trajet.setPoints(geoPoints);
                        trajet.setColor(0xFF0000FF);
                        trajet.setWidth(5f);
                        mapView.getOverlays().add(trajet);

                        if (!geoPoints.isEmpty()) {
                            BoundingBox box = BoundingBox.fromGeoPoints(geoPoints);
                            mapView.zoomToBoundingBox(box, true, 100);
                        }
                        mapView.invalidate();
                    }
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Erreur lors du chargement des points", Toast.LENGTH_SHORT).show();
                });

    }


    public void onClickRetourAccueil(View view) {
        Intent intent = new Intent(this, HomeActivity.class);
        startActivity(intent);
        finish();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (mapView != null) mapView.onResume();
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (mapView != null) mapView.onPause();
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }

    private void exportGPX(List<GeoPoint> points, String voyageNom) {
        if (points.isEmpty()) {
            Toast.makeText(this, "Aucun point à exporter", Toast.LENGTH_SHORT).show();
            return;
        }

        StringBuilder gpx = new StringBuilder();
        gpx.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
        gpx.append("<gpx version=\"1.1\" creator=\"ProjetAndroid\">\n");
        gpx.append("<trk><name>").append(voyageNom).append("</name><trkseg>\n");

        for (GeoPoint p : points) {
            gpx.append("<trkpt lat=\"").append(p.getLatitude())
                    .append("\" lon=\"").append(p.getLongitude())
                    .append("\" />\n");
        }

        gpx.append("</trkseg></trk></gpx>");

        try {
            File dir = new File(getExternalFilesDir(null), "exports");
            if (!dir.exists()) dir.mkdirs();

            File file = new File(dir, voyageNom + ".gpx");
            FileOutputStream fos = new FileOutputStream(file);
            fos.write(gpx.toString().getBytes());
            fos.close();

            Toast.makeText(this, "Fichier GPX exporté", Toast.LENGTH_SHORT).show();

            Intent intent = new Intent(Intent.ACTION_SEND);
            intent.setType("application/gpx+xml");
            intent.putExtra(Intent.EXTRA_SUBJECT, "Fichier GPX - " + voyageNom);
            intent.putExtra(Intent.EXTRA_TEXT, "Voici le fichier GPX du voyage : " + voyageNom);

            intent.putExtra(Intent.EXTRA_STREAM, androidx.core.content.FileProvider.getUriForFile(
                    this,
                    getApplicationContext().getPackageName() + ".provider",
                    file
            ));

            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(intent, "Envoyer le fichier GPX avec :"));

        } catch (IOException e) {
            e.printStackTrace();
            Toast.makeText(this, "Erreur export GPX", Toast.LENGTH_SHORT).show();
        }
    }
}
