package com.example.gps_app;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class LocationAdapter extends RecyclerView.Adapter<LocationAdapter.ViewHolder> {
    private List<LocationObject> locations;
    private OnLocationClickListener listener;
    private Context context; // Add context reference

    public interface OnLocationClickListener {
        void onLocationClick(LocationObject location);
        void onLocationDelete(LocationObject location);
        void onLocationEdit(LocationObject location); // Make sure this exists
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView textLocationName, Longitude, Latitude;
        ImageView delete, edit;

        public ViewHolder(View itemView) {
            super(itemView);
            textLocationName = itemView.findViewById(R.id.text_location_name);
            Longitude = itemView.findViewById(R.id.Longitude);
            Latitude = itemView.findViewById(R.id.Latitude);
            edit = itemView.findViewById(R.id.editbutton);
            delete = itemView.findViewById(R.id.deletebutton);
        }
    }

    // Updated constructor to accept context
    public LocationAdapter(List<LocationObject> locations, OnLocationClickListener listener, Context context) {
        this.locations = locations;
        this.listener = listener;
        this.context = context;
    }

    @Override
    public ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_location, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(ViewHolder holder, int position) {
        LocationObject location = locations.get(position);
        holder.textLocationName.setText(location.getLocation_Name());
        holder.Longitude.setText("Longitude: " + location.getLongitude());
        holder.Latitude.setText("Latitude: " + location.getLatitude());

        // Item click
        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onLocationClick(location);
            }
        });

        // Delete button click - FIXED
        holder.delete.setOnClickListener(v -> {
            if (listener != null) {
                listener.onLocationDelete(location);
            }
        });

        // Edit button click
        holder.edit.setOnClickListener(v -> {
            if (listener != null) {
                listener.onLocationEdit(location);
            }
        });
    }

    @Override
    public int getItemCount() {
        return locations.size();
    }
}