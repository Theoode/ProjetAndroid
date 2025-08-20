package fr.upjv.projetandroid;

import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

// Adapter pour une recyclerView. Permet d'afficher la liste de voyages
public class VoyageAdapter extends RecyclerView.Adapter<VoyageAdapter.VoyageViewHolder> {

    private final List<Voyage> voyageList;

    public VoyageAdapter(List<Voyage> voyageList) {
        this.voyageList = voyageList;
    } // constructeur

    public static class VoyageViewHolder extends RecyclerView.ViewHolder { // Sert à référencer les vues avec un ID
        TextView nomText;

        public VoyageViewHolder(View itemView) {
            super(itemView);
            nomText = itemView.findViewById(R.id.textNomVoyage);
        }
    }

    @NonNull
    @Override
    public VoyageViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) { // Créé un item
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.layout_item_voyage, parent, false);
        return new VoyageViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull VoyageViewHolder holder, int position) { // Lie un voyage à un élément de la liste ViewHolder
        Voyage voyage = voyageList.get(position);
        holder.nomText.setText(voyage.getNom());

        holder.itemView.setOnClickListener(v -> {
            Intent intent = new Intent(v.getContext(), DetailVoyage.class);
            intent.putExtra("voyageId", voyage.getId());
            intent.putExtra("voyageNom", voyage.getNom());
            v.getContext().startActivity(intent);
        });
    }

    @Override
    public int getItemCount() { // Retourne le nombre total de voyages à afficher (la taille de la liste).
        return voyageList.size();
    }
}
