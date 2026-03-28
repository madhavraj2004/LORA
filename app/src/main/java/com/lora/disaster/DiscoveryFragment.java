package com.lora.disaster;

import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.appbar.MaterialToolbar;

public class DiscoveryFragment extends Fragment {

    private DiscoveryViewModel viewModel;
    private DeviceAdapter adapter;
    private Button btnScan;
    private TextView tvStatus;
    private boolean scanning = false;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             ViewGroup container, Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_discovery, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        AppViewModelFactory factory =
                new AppViewModelFactory(requireActivity().getApplication());

        viewModel = new ViewModelProvider(requireActivity(), factory)
                .get(DiscoveryViewModel.class);
        MaterialToolbar toolbar = view.findViewById(R.id.toolbar);
        toolbar.setTitleTextColor(Color.WHITE);
        toolbar.setNavigationIcon(R.drawable.ic_back);
        toolbar.setNavigationIconTint(Color.WHITE);
        toolbar.setNavigationOnClickListener(v ->
                Navigation.findNavController(view).navigateUp());

        tvStatus = view.findViewById(R.id.tv_status);
        btnScan  = view.findViewById(R.id.btn_scan);

        RecyclerView rv = view.findViewById(R.id.rv_devices);
        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new DeviceAdapter(this::onDeviceTap);
        rv.setAdapter(adapter);

        btnScan.setOnClickListener(v -> toggleScan());

        view.findViewById(R.id.btn_connect_all).setOnClickListener(v ->
                viewModel.connectAll(this::onConnected, this::onDisconnected));

        // Observe scan results
        viewModel.getDiscoveredDevices().observe(getViewLifecycleOwner(), devices -> {
            adapter.submitList(devices);
            tvStatus.setText(devices.size() + " device" +
                    (devices.size() != 1 ? "s" : "") + " found");
        });

        // Observe connected set to update UI
        viewModel.getConnectedMacs().observe(getViewLifecycleOwner(), macs ->
                adapter.setConnectedMacs(macs));
    }

    private void toggleScan() {

        android.bluetooth.BluetoothAdapter adapter =
                android.bluetooth.BluetoothAdapter.getDefaultAdapter();

        if (adapter != null && !adapter.isEnabled()) {
            startActivity(new android.content.Intent(
                    android.bluetooth.BluetoothAdapter.ACTION_REQUEST_ENABLE));
            return;
        }

        if (scanning) {
            viewModel.stopScan();
            btnScan.setText("Start scan");
            tvStatus.setText("Scan stopped");
        } else {
            viewModel.startScan();
            btnScan.setText("Stop scan");
            tvStatus.setText("Scanning for LoRa devices...");
        }
        scanning = !scanning;
    }
    private boolean isBluetoothEnabled() {
        android.bluetooth.BluetoothManager manager =
                (android.bluetooth.BluetoothManager)
                        requireContext().getSystemService(android.content.Context.BLUETOOTH_SERVICE);

        android.bluetooth.BluetoothAdapter adapter = manager.getAdapter();
        return adapter != null && adapter.isEnabled();
    }
    private void onDeviceTap(DeviceEntity device) {
        if (viewModel.isConnected(device.mac)) {
            // Already connected — open chat
            Bundle args = new Bundle();
            args.putString("conversationId", device.mac);
            args.putString("displayName", device.name != null ? device.name : device.mac);
            Navigation.findNavController(requireView()).navigate(R.id.to_chat, args);
        } else {
            // Connect
            tvStatus.setText("Connecting to " + device.name + "...");
            viewModel.connectTo(device.mac, device.name,
                    this::onConnected, this::onDisconnected);
        }
    }

    private void onConnected(String mac) {
        requireActivity().runOnUiThread(() -> {
            Toast.makeText(requireContext(), "Connected: " + mac, Toast.LENGTH_SHORT).show();
            tvStatus.setText("Connected to " + mac);
        });
    }

    private void onDisconnected(String mac) {
        requireActivity().runOnUiThread(() ->
                tvStatus.setText("Disconnected: " + mac));
    }
}