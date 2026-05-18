package com.yourname.homereminder;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;

import java.util.List;

public class FavoritesAdapter extends RecyclerView.Adapter<FavoritesAdapter.FavViewHolder> {

    private final List<FavoriteItem> favorites;
    private final Context context;
    private final OnFavActionListener listener;

    // Interface for callbacks
    public interface OnFavActionListener {
        void onSelect(FavoriteItem item);
        void onDelete(FavoriteItem item);
    }

    public FavoritesAdapter(List<FavoriteItem> favorites, Context context, OnFavActionListener listener) {
        this.favorites = favorites;
        this.context = context;
        this.listener = listener;
    }

    @NonNull
    @Override
    public FavViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(context).inflate(R.layout.item_favorite, parent, false);
        return new FavViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull FavViewHolder holder, int position) {
        FavoriteItem item = favorites.get(position);
        holder.txtFavName.setText(item.getName());

        holder.btnSelectFav.setOnClickListener(v -> listener.onSelect(item));
        holder.btnDeleteFav.setOnClickListener(v -> listener.onDelete(item));
    }

    @Override
    public int getItemCount() {
        return favorites.size();
    }

    static class FavViewHolder extends RecyclerView.ViewHolder {
        TextView txtFavName;
        MaterialButton btnSelectFav;
        ImageButton btnDeleteFav;


        public FavViewHolder(@NonNull View itemView) {
            super(itemView);
            txtFavName = itemView.findViewById(R.id.txtFavName);
            btnSelectFav = itemView.findViewById(R.id.btnSelectFav);
            btnDeleteFav = itemView.findViewById(R.id.btnDeleteFav);
        }
    }
}

