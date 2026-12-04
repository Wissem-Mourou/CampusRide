package fm.mrc.campusride.ui.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.List;

import fm.mrc.campusride.R;
import fm.mrc.campusride.model.AdminUserRow;
import fm.mrc.campusride.service.CampusUtils;

public class AdminUserAdapter extends RecyclerView.Adapter<AdminUserAdapter.AdminUserVH> {

    public interface OnToggleStatusListener {
        void onToggleStatus(AdminUserRow row, String nextStatus);
    }

    private final List<AdminUserRow> items = new ArrayList<>();
    private final String currentUid;
    private final OnToggleStatusListener listener;

    public AdminUserAdapter(String currentUid, OnToggleStatusListener listener) {
        this.currentUid = currentUid != null ? currentUid : "";
        this.listener = listener;
    }

    public void submitList(List<AdminUserRow> list) {
        items.clear();
        if (list != null) items.addAll(list);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public AdminUserVH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_admin_user, parent, false);
        return new AdminUserVH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull AdminUserVH holder, int position) {
        AdminUserRow row = items.get(position);
        Context ctx = holder.itemView.getContext();

        holder.tvName.setText((row.prenom + " " + row.nom).trim());
        String uni = row.universityDomain.isEmpty() ? "Domaine standard" : row.universityDomain;
        holder.tvMeta.setText("Rôle : " + row.role + " · " + uni);
        holder.tvStatus.setText(CampusUtils.formatUserStatusLabel(row.statut));
        holder.tvStatus.setTextColor(CampusUtils.formatUserStatusColor(ctx, row.statut));

        if (currentUid.equals(row.uid)) {
            holder.btnToggle.setVisibility(View.GONE);
        } else {
            holder.btnToggle.setVisibility(View.VISIBLE);
            boolean active = "actif".equalsIgnoreCase(row.statut);
            String nextStatus = active ? "suspendu" : "actif";
            holder.btnToggle.setText(active ? "Suspendre" : "Réactiver");
            int color = ContextCompat.getColor(ctx, active ? R.color.cr_error : R.color.cr_success);
            holder.btnToggle.setTextColor(color);
            holder.btnToggle.setOnClickListener(v -> listener.onToggleStatus(row, nextStatus));
        }
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class AdminUserVH extends RecyclerView.ViewHolder {
        final TextView tvName, tvMeta, tvStatus;
        final MaterialButton btnToggle;

        AdminUserVH(@NonNull View itemView) {
            super(itemView);
            tvName = itemView.findViewById(R.id.tvAdminUserName);
            tvMeta = itemView.findViewById(R.id.tvAdminUserMeta);
            tvStatus = itemView.findViewById(R.id.tvAdminUserStatus);
            btnToggle = itemView.findViewById(R.id.btnAdminToggleUser);
        }
    }
}
