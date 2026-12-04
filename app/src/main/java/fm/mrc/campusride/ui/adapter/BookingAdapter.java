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
import fm.mrc.campusride.model.PassengerBooking;
import fm.mrc.campusride.service.CampusUtils;

public class BookingAdapter extends RecyclerView.Adapter<BookingAdapter.BookingVH> {

    public interface Listener {
        void onOpenRide(PassengerBooking booking);
        void onOpenCoordination(PassengerBooking booking);
        void onRateDriver(PassengerBooking booking);
        void onCancelBooking(PassengerBooking booking);
    }

    private final List<PassengerBooking> items = new ArrayList<>();
    private final Listener listener;

    public BookingAdapter(Listener listener) {
        this.listener = listener;
    }

    public void submitList(List<PassengerBooking> bookings) {
        items.clear();
        if (bookings != null) items.addAll(bookings);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public BookingVH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_passenger_booking, parent, false);
        return new BookingVH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull BookingVH holder, int position) {
        PassengerBooking b = items.get(position);
        Context ctx = holder.itemView.getContext();

        holder.tvRoute.setText(b.villeDepart + " → " + b.villeArrivee);
        holder.tvStatus.setText(CampusUtils.formatBookingStatusLabel(b.statutDemande));
        holder.tvStatus.setTextColor(CampusUtils.formatBookingStatusColor(ctx, b.statutDemande));

        String meta = b.dateTrajet + " · " + b.heureDepart + " · " + b.nbPlaces + " place(s) · " + b.prix + " DT";
        holder.tvMeta.setText(meta);
        holder.tvDriver.setText("Conducteur : " + b.prenom + " " + b.nom
                + " (Trajet : " + CampusUtils.formatRideStatusLabel(b.statutTrajet) + ")");

        boolean canCoord = "acceptee".equals(b.statutDemande);
        boolean canRate = "acceptee".equals(b.statutDemande)
                && "termine".equals(b.statutTrajet)
                && !b.hasRated;
        boolean canCancel = ("en_attente".equals(b.statutDemande) || "acceptee".equals(b.statutDemande))
                && !"termine".equals(b.statutTrajet)
                && !"annule".equals(b.statutTrajet);

        holder.btnCoord.setVisibility(canCoord ? View.VISIBLE : View.GONE);
        holder.btnRate.setVisibility(canRate ? View.VISIBLE : View.GONE);
        holder.btnCancel.setVisibility(canCancel ? View.VISIBLE : View.GONE);

        holder.itemView.setOnClickListener(v -> listener.onOpenRide(b));
        holder.btnCoord.setOnClickListener(v -> listener.onOpenCoordination(b));
        holder.btnRate.setOnClickListener(v -> listener.onRateDriver(b));
        holder.btnCancel.setOnClickListener(v -> listener.onCancelBooking(b));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class BookingVH extends RecyclerView.ViewHolder {
        final TextView tvRoute, tvStatus, tvMeta, tvDriver;
        final MaterialButton btnCoord, btnRate, btnCancel;

        BookingVH(@NonNull View itemView) {
            super(itemView);
            tvRoute = itemView.findViewById(R.id.tvPbRoute);
            tvStatus = itemView.findViewById(R.id.tvPbStatus);
            tvMeta = itemView.findViewById(R.id.tvPbMeta);
            tvDriver = itemView.findViewById(R.id.tvPbDriver);
            btnCoord = itemView.findViewById(R.id.btnPbCoord);
            btnRate = itemView.findViewById(R.id.btnPbRate);
            btnCancel = itemView.findViewById(R.id.btnPbCancel);
        }
    }
}
