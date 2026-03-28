package com.lora.disaster;

import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

public class DeviceAdapter extends RecyclerView.Adapter<DeviceAdapter.VH> {

    private List<DeviceEntity> devices = new ArrayList<>();
    private Set<String> connectedMacs = new HashSet<>();
    private final Consumer<DeviceEntity> onClick;

    public DeviceAdapter(Consumer<DeviceEntity> onClick) { this.onClick = onClick; }

    public void submitList(List<DeviceEntity> list) {
        this.devices = list;
        notifyDataSetChanged();
    }

    public void setConnectedMacs(Set<String> macs) {
        this.connectedMacs = macs;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new VH(LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_device, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int pos) {
        DeviceEntity d = devices.get(pos);
        boolean connected = connectedMacs.contains(d.mac);

        h.name.setText(d.name != null ? d.name : d.mac);
        h.mac.setText(d.mac);
        h.avatar.setText(getInitials(d.name));
        h.avatar.setBackgroundTintList(
                ColorStateList.valueOf(connected ? 0xFF1D9E75 : 0xFF378ADD));

        // Status pill
        h.status.setText(connected ? "Connected" : "Tap to connect");
        h.status.setBackgroundTintList(ColorStateList.valueOf(
                connected ? 0xFFEAF3DE : 0xFFF1EFE8));
        h.status.setTextColor(connected ? 0xFF27500A : 0xFF5F5E5A);

        // Draw RSSI bars
        drawRssiBars(h.rssiBars, d.rssi);

        h.itemView.setOnClickListener(v -> onClick.accept(d));
    }

    private void drawRssiBars(LinearLayout container, int rssi) {
        container.removeAllViews();
        // rssi ranges: > -60 = excellent(5), -60 to -70 = good(4),
        //              -70 to -80 = fair(3), -80 to -90 = weak(2), else poor(1)
        int bars = rssi > -60 ? 5 : rssi > -70 ? 4 : rssi > -80 ? 3 : rssi > -90 ? 2 : 1;
        int dp = (int) (container.getContext().getResources().getDisplayMetrics().density);
        for (int i = 1; i <= 5; i++) {
            View bar = new View(container.getContext());
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(4 * dp, (3 + i * 3) * dp);
            lp.setMargins(2 * dp, 0, 0, 0);
            bar.setLayoutParams(lp);
            bar.setBackgroundColor(i <= bars ? 0xFF1B6CA8 : 0xFFDDD);
            container.addView(bar);
        }
    }

    private String getInitials(String name) {
        if (name == null) return "?";
        String[] p = name.replace("LORA_", "").split("_");
        if (p.length >= 2) return p[0].substring(0, 1) + p[p.length-1].substring(0, 1);
        return name.substring(0, Math.min(2, name.length())).toUpperCase();
    }

    @Override public int getItemCount() { return devices.size(); }

    static class VH extends RecyclerView.ViewHolder {
        TextView avatar, name, mac, status;
        LinearLayout rssiBars;
        VH(View v) {
            super(v);
            avatar   = v.findViewById(R.id.tv_avatar);
            name     = v.findViewById(R.id.tv_name);
            mac      = v.findViewById(R.id.tv_mac);
            status   = v.findViewById(R.id.tv_status);
            rssiBars = v.findViewById(R.id.rssi_bars);
        }
    }
}