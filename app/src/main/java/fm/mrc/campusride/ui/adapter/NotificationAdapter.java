package fm.mrc.campusride.ui.adapter;

import android.graphics.Typeface;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

import fm.mrc.campusride.R;
import fm.mrc.campusride.model.NotificationItem;

public class NotificationAdapter extends RecyclerView.Adapter<NotificationAdapter.NotifVH> {

    public interface OnNotificationClickListener {
        void onNotificationClick(NotificationItem item);
    }

    private final List<NotificationItem> items = new ArrayList<>();
    private final OnNotificationClickListener listener;

    public NotificationAdapter(OnNotificationClickListener listener) {
        this.listener = listener;
    }

    public void submitList(List<NotificationItem> list) {
        items.clear();
        if (list != null) items.addAll(list);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public NotifVH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_notification, parent, false);
        return new NotifVH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull NotifVH holder, int position) {
        NotificationItem item = items.get(position);
        holder.tvMessage.setText(item.message);
        holder.tvDate.setText(item.dateNotification);
        holder.dot.setVisibility(item.read ? View.GONE : View.VISIBLE);
        holder.tvMessage.setTypeface(null, item.read ? Typeface.NORMAL : Typeface.BOLD);
        holder.itemView.setOnClickListener(v -> listener.onNotificationClick(item));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class NotifVH extends RecyclerView.ViewHolder {
        final View dot;
        final TextView tvMessage, tvDate;

        NotifVH(@NonNull View itemView) {
            super(itemView);
            dot = itemView.findViewById(R.id.viewNotifUnreadDot);
            tvMessage = itemView.findViewById(R.id.tvNotifMessage);
            tvDate = itemView.findViewById(R.id.tvNotifDate);
        }
    }
}
