package fm.mrc.campusride.ui.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.List;

import fm.mrc.campusride.R;
import fm.mrc.campusride.model.DriverRide;
import fm.mrc.campusride.model.DriverRideBooking;
import fm.mrc.campusride.service.CampusUtils;

public class DriverRideAdapter extends RecyclerView.Adapter<DriverRideAdapter.DriverRideVH> {

    public interface Listener {
        void onEdit(DriverRide ride);
        void onFinish(DriverRide ride);
        void onCancel(DriverRide ride);
        void onOpenCoordination(DriverRide ride, DriverRideBooking acceptedBooking);
        void onRespondBooking(DriverRide ride, DriverRideBooking booking, String decision);
    }

    private final List<DriverRide> items = new ArrayList<>();
    private final Listener listener;

    public DriverRideAdapter(Listener listener) {
        this.listener = listener;
    }

    public void submitList(List<DriverRide> rides) {
        items.clear();
        if (rides != null) items.addAll(rides);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public DriverRideVH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_driver_ride, parent, false);
        return new DriverRideVH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull DriverRideVH holder, int position) {
        DriverRide ride = items.get(position);
        Context ctx = holder.itemView.getContext();

        holder.tvRoute.setText(ride.villeDepart + " → " + ride.villeArrivee);
        holder.tvStatus.setText(CampusUtils.formatRideStatusLabel(ride.statut));
        holder.tvStatus.setTextColor(CampusUtils.formatRideStatusColor(ctx, ride.statut));

        String meta = ride.dateTrajet + " · " + ride.heureDepart
                + " · " + ride.placesDisponibles + "/" + ride.placesTotales + " places · " + ride.prix + " DT";
        holder.tvMeta.setText(meta);

        boolean isTerminal = "termine".equals(ride.statut) || "annule".equals(ride.statut);
        boolean isOpen = "ouvert".equals(ride.statut);

        holder.btnEdit.setVisibility(isOpen ? View.VISIBLE : View.GONE);
        holder.btnFinish.setVisibility(!isTerminal ? View.VISIBLE : View.GONE);
        holder.btnCancel.setVisibility(!isTerminal ? View.VISIBLE : View.GONE);

        holder.btnEdit.setOnClickListener(v -> listener.onEdit(ride));
        holder.btnFinish.setOnClickListener(v -> listener.onFinish(ride));
        holder.btnCancel.setOnClickListener(v -> listener.onCancel(ride));

        DriverRideBooking firstAccepted = null;
        holder.llRequestsContainer.removeAllViews();

        if (ride.demandes.isEmpty()) {
            holder.tvRequestsTitle.setText("Aucune demande reçue pour ce trajet");
        } else {
            holder.tvRequestsTitle.setText("Demandes de réservation (" + ride.demandes.size() + ")");
            LayoutInflater inflater = LayoutInflater.from(ctx);
            for (DriverRideBooking b : ride.demandes) {
                if ("acceptee".equals(b.statut) && firstAccepted == null) {
                    firstAccepted = b;
                }
                View row = inflater.inflate(R.layout.item_driver_booking_row, holder.llRequestsContainer, false);
                TextView tvName = row.findViewById(R.id.tvReqPassengerName);
                TextView tvDet = row.findViewById(R.id.tvReqDetails);
                MaterialButton btnAcc = row.findViewById(R.id.btnReqAccept);
                MaterialButton btnRef = row.findViewById(R.id.btnReqRefuse);
                TextView tvBadge = row.findViewById(R.id.tvReqStatusBadge);

                tvName.setText((b.prenom + " " + b.nom).trim());
                tvDet.setText(b.nbPlaces + " place(s)");

                if ("en_attente".equals(b.statut) && !isTerminal) {
                    btnAcc.setVisibility(View.VISIBLE);
                    btnRef.setVisibility(View.VISIBLE);
                    tvBadge.setVisibility(View.GONE);
                    btnAcc.setOnClickListener(v -> listener.onRespondBooking(ride, b, "acceptee"));
                    btnRef.setOnClickListener(v -> listener.onRespondBooking(ride, b, "refusee"));
                } else {
                    btnAcc.setVisibility(View.GONE);
                    btnRef.setVisibility(View.GONE);
                    tvBadge.setVisibility(View.VISIBLE);
                    tvBadge.setText(CampusUtils.formatBookingStatusLabel(b.statut));
                    tvBadge.setTextColor(CampusUtils.formatBookingStatusColor(ctx, b.statut));
                }
                holder.llRequestsContainer.addView(row);
            }
        }

        if (firstAccepted != null) {
            final DriverRideBooking targetBooking = firstAccepted;
            holder.btnCoord.setVisibility(View.VISIBLE);
            holder.btnCoord.setOnClickListener(v -> listener.onOpenCoordination(ride, targetBooking));
        } else {
            holder.btnCoord.setVisibility(View.GONE);
        }
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class DriverRideVH extends RecyclerView.ViewHolder {
        final TextView tvRoute, tvStatus, tvMeta, tvRequestsTitle;
        final MaterialButton btnEdit, btnFinish, btnCancel, btnCoord;
        final LinearLayout llRequestsContainer;

        DriverRideVH(@NonNull View itemView) {
            super(itemView);
            tvRoute = itemView.findViewById(R.id.tvDrRoute);
            tvStatus = itemView.findViewById(R.id.tvDrStatus);
            tvMeta = itemView.findViewById(R.id.tvDrMeta);
            tvRequestsTitle = itemView.findViewById(R.id.tvDrRequestsTitle);
            btnEdit = itemView.findViewById(R.id.btnDrEdit);
            btnFinish = itemView.findViewById(R.id.btnDrFinish);
            btnCancel = itemView.findViewById(R.id.btnDrCancel);
            btnCoord = itemView.findViewById(R.id.btnDrCoord);
            llRequestsContainer = itemView.findViewById(R.id.llDrRequestsContainer);
        }
    }
}
