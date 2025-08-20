package fr.upjv.projetandroid;

import android.app.Activity;
import android.content.Intent;
import android.view.Gravity;
import android.widget.Toast;

import androidx.annotation.NonNull;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.firebase.firestore.FirebaseFirestore;

public class MenuNavigation {

    public static void setupNavigation(@NonNull Activity activity, @NonNull BottomNavigationView navView, int selectedItemId) {

        navView.setSelectedItemId(selectedItemId);

        String deviceId = IdExpediteur.getDeviceId(activity.getApplicationContext());


        navView.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();

            if (itemId == selectedItemId) {
                return true;
            }

            FirebaseFirestore db = FirebaseFirestore.getInstance();

            if (itemId == R.id.nav_home) {
                if (!(activity instanceof HomeActivity)) {
                    activity.startActivity(new Intent(activity, HomeActivity.class));
                    activity.overridePendingTransition(0, 0);
                }
                return true;

            } else if (itemId == R.id.nav_new) {
                // Vérifie si un voyage est en cours avant d'ouvrir NouveauVoyage
                db.collection("voyages")
                        .whereEqualTo("statut", 0)
                        .whereEqualTo("expediteur", deviceId)
                        .get()
                        .addOnSuccessListener(snapshot -> {
                            if (snapshot.isEmpty()) {
                                activity.startActivity(new Intent(activity, NouveauVoyage.class));
                                activity.overridePendingTransition(0, 0);
                            } else {
                                AfficherToastHautPage(activity, "Un voyage est déjà en cours");
                            }
                        })
                        .addOnFailureListener(e -> AfficherToastHautPage(activity, "Erreur de vérification"));
                return true;  // Toujours true ici car on gère asynchrone

            } else if (itemId == R.id.nav_current) {
                db.collection("voyages")
                        .whereEqualTo("statut", 0)
                        .whereEqualTo("expediteur", deviceId)
                        .get()
                        .addOnSuccessListener(snapshot -> {
                            if (!snapshot.isEmpty()) {
                                String voyageId = snapshot.getDocuments().get(0).getId();
                                Intent intent = new Intent(activity, AjouterPoint.class);
                                intent.putExtra("voyageId", voyageId);
                                intent.putExtra("mode", "Manuel");
                                activity.startActivity(intent);
                                activity.overridePendingTransition(0, 0);
                            } else {
                                AfficherToastHautPage(activity, "Aucun voyage en cours. Créez d'abord un nouveau voyage.");
                            }
                        })
                        .addOnFailureListener(e -> AfficherToastHautPage(activity, "Erreur de vérification du voyage en cours"));
                return true;
            }

            return false;
        });
    }


    private static void AfficherToastHautPage(Activity activity, String message) {
        Toast toast = Toast.makeText(activity, message, Toast.LENGTH_SHORT);
        toast.setGravity(Gravity.TOP | Gravity.CENTER_HORIZONTAL, 0, 100);
        toast.show();
    }
}
