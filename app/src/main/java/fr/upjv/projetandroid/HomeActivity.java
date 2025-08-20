package fr.upjv.projetandroid;

import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.List;

public class HomeActivity extends AppCompatActivity {

    private RecyclerView recyclerView;
    private RecyclerView recyclerViewAutres;
    private BottomNavigationView bottomNavigationView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.layout_activity_home);

        recyclerView = findViewById(R.id.recyclerViewVoyages);
        recyclerViewAutres = findViewById(R.id.recyclerViewAutresVoyages);
        bottomNavigationView = findViewById(R.id.bottom_navigation);

        recyclerView.setLayoutManager(new GridLayoutManager(this, 2));
        recyclerViewAutres.setLayoutManager(new GridLayoutManager(this, 2));

        MenuNavigation.setupNavigation(this, bottomNavigationView, R.id.nav_home);

        FirebaseFirestore db = FirebaseFirestore.getInstance();
        String deviceId = IdExpediteur.getDeviceId(getApplicationContext());

        List<Voyage> mesVoyages = new ArrayList<>();
        List<Voyage> autresVoyages = new ArrayList<>();

        VoyageAdapter mesAdapter = new VoyageAdapter(mesVoyages);
        VoyageAdapter autresAdapter = new VoyageAdapter(autresVoyages);

        recyclerView.setAdapter(mesAdapter);
        recyclerViewAutres.setAdapter(autresAdapter);

        // Récupérer MES voyages
        db.collection("voyages")
                .whereEqualTo("statut", 1)
                .whereEqualTo("expediteur", deviceId)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    mesVoyages.clear();
                    for (QueryDocumentSnapshot doc : queryDocumentSnapshots) {
                        Voyage voyage = doc.toObject(Voyage.class);
                        voyage.setId(doc.getId());
                        mesVoyages.add(voyage);
                    }
                    mesAdapter.notifyDataSetChanged();
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Erreur Firebase (mes voyages): " + e.getMessage(), Toast.LENGTH_SHORT).show());

        // Récupérer les AUTRES voyages
        db.collection("voyages")
                .whereEqualTo("statut", 1)
                .whereNotEqualTo("expediteur", deviceId)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    autresVoyages.clear();
                    for (QueryDocumentSnapshot doc : queryDocumentSnapshots) {
                        Voyage voyage = doc.toObject(Voyage.class);
                        voyage.setId(doc.getId());
                        autresVoyages.add(voyage);
                    }
                    autresAdapter.notifyDataSetChanged();
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Erreur Firebase (autres voyages): " + e.getMessage(), Toast.LENGTH_SHORT).show());
    }
}
