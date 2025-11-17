package com.example.gps_app;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.recyclerview.widget.RecyclerView;

import com.example.gps_app.LocationObject;
import com.example.gps_app.R;

import java.util.List;

public class LocationAdapter extends RecyclerView.Adapter<LocationAdapter.ViewHolder> {
    private List<LocationObject> locations;
    private OnLocationClickListener listener;

    public interface OnLocationClickListener {
        void onLocationClick(LocationObject location);
        void onLocationDelete(LocationObject location);
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView textLocationName, Longitude, Latitude;



        public ViewHolder(View itemView) {
            super(itemView);
            textLocationName = itemView.findViewById(R.id.text_location_name);
            Longitude = itemView.findViewById(R.id.Longitude);
            Latitude = itemView.findViewById(R.id.Latitude);

        }
    }

    public LocationAdapter(List<LocationObject> locations, OnLocationClickListener listener) {
        this.locations = locations;
        this.listener = listener;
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
        holder.Longitude.setText("Longitude: " + String.valueOf(location.getLongitude()));
        holder.Latitude.setText("Latitude: " + String.valueOf(location.getLatitude()));

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onLocationClick(location);
            }
        });


    }

    @Override
    public int getItemCount() {
        return locations.size();
    }
}