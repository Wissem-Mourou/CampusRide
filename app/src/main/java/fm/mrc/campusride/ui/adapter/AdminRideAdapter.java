package fm.mrc.campusride.ui.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.List;

import fm.mrc.campusride.R;
import fm.mrc.campusride.model.Ride;
import fm.mrc.campusride.service.CampusUtils;

public class AdminRideAdapter extends RecyclerView.Adapter<AdminRideAdapter.AdminRideVH> {

    public interface OnCancelRideListener {
        void onCancelRide(Ride ride);
    }

    private final List<Ride> items = new ArrayList<>();
    private final OnCancelRideListener listener;

    public AdminRideAdapter(OnCancelRideListener listener) {
        this.listener = listener;
    }

    public void submitList(List<Ride> list) {
        items.clear();
        if (list != null) items.addAll(list);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public AdminRideVH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_admin_ride, parent, false);
        return new AdminRideVH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull AdminRideVH holder, int position) {
        Ride ride = items.get(position);
        Context ctx = holder.itemView.getContext();

        holder.tvRoute.setText(ride.villeDepart + " → " + ride.villeArrivee);
        holder.tvMeta.setText(ride.dateTrajet + " · " + ride.heureDepart + " · "
                + ride.conducteurPrenom + " " + ride.conducteurNom + " · " + ride.prix + " DT");
        holder.tvStatus.setText(CampusUtils.formatRideStatusLabel(ride.statut));
        holder.tvStatus.setTextColor(CampusUtils.formatRideStatusColor(ctx, ride.statut));

        boolean canCancel = !"annule".equals(ride.statut) && !"termine".equals(ride.statut);
        holder.btnCancel.setVisibility(canCancel ? View.VISIBLE : View.GONE);
        holder.btnCancel.setOnClickListener(v -> listener.onCancelRide(ride));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class AdminRideVH extends RecyclerView.ViewHolder {
        final TextView tvRoute, tvMeta, tvStatus;
        final MaterialButton btnCancel;

        AdminRideVH(@NonNull View itemView) {
            super(itemView);
            tvRoute = itemView.findViewById(R.id.tvAdminRideRoute);
            tvMeta = itemView.findViewById(R.id.tvAdminRideMeta);
            tvStatus = itemView.findViewById(R.id.tvAdminRideStatus);
            btnCancel = itemView.findViewById(R.id.btnAdminCancelRide);
        }
    }
}
