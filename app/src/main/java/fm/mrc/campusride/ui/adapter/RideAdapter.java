package fm.mrc.campusride.ui.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

import fm.mrc.campusride.R;
import fm.mrc.campusride.model.Ride;

public class RideAdapter extends RecyclerView.Adapter<RideAdapter.RideVH> {

    public interface OnRideClickListener {
        void onRideClick(Ride ride);
    }

    private final List<Ride> items = new ArrayList<>();
    private final OnRideClickListener listener;

    public RideAdapter(OnRideClickListener listener) {
        this.listener = listener;
    }

    public void submitList(List<Ride> rides) {
        items.clear();
        if (rides != null) items.addAll(rides);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public RideVH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_ride, parent, false);
        return new RideVH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull RideVH holder, int position) {
        Ride ride = items.get(position);
        holder.tvRoute.setText(ride.villeDepart + " → " + ride.villeArrivee);
        holder.tvPrice.setText(ride.prix + " DT");

        StringBuilder pts = new StringBuilder();
        if (!ride.pickupPoint.isEmpty()) pts.append(ride.pickupPoint);
        if (!ride.dropoffPoint.isEmpty()) {
            if (pts.length() > 0) pts.append(" → ");
            pts.append(ride.dropoffPoint);
        }
        if (pts.length() > 0) {
            holder.tvPoints.setVisibility(View.VISIBLE);
            holder.tvPoints.setText(pts.toString());
        } else {
            holder.tvPoints.setVisibility(View.GONE);
        }

        String dt = ride.dateTrajet + " · " + ride.heureDepart;
        if (ride.durationText != null && !ride.durationText.isEmpty()) {
            dt += " · " + ride.durationText;
        }
        holder.tvDateTime.setText(dt);
        holder.tvSeats.setText(ride.placesDisponibles + " place(s)");
        holder.tvDriver.setText(ride.conducteurPrenom + " " + ride.conducteurNom + " · " + ride.conducteurNote);

        if (ride.estRecurrent && !ride.joursRecurrence.isEmpty()) {
            holder.tvRecurring.setVisibility(View.VISIBLE);
            holder.tvRecurring.setText("Récurrent (" + String.join(", ", ride.joursRecurrence) + ")");
        } else {
            holder.tvRecurring.setVisibility(View.GONE);
        }

        holder.itemView.setOnClickListener(v -> listener.onRideClick(ride));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class RideVH extends RecyclerView.ViewHolder {
        final TextView tvRoute, tvPrice, tvPoints, tvDateTime, tvSeats, tvDriver, tvRecurring;

        RideVH(@NonNull View itemView) {
            super(itemView);
            tvRoute = itemView.findViewById(R.id.tvItemRideRoute);
            tvPrice = itemView.findViewById(R.id.tvItemRidePrice);
            tvPoints = itemView.findViewById(R.id.tvItemRidePoints);
            tvDateTime = itemView.findViewById(R.id.tvItemRideDateTime);
            tvSeats = itemView.findViewById(R.id.tvItemRideSeats);
            tvDriver = itemView.findViewById(R.id.tvItemRideDriver);
            tvRecurring = itemView.findViewById(R.id.tvItemRideRecurring);
        }
    }
}
