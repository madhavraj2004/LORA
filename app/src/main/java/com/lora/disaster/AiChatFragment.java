package com.lora.disaster;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.os.IBinder;
import android.provider.MediaStore;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.appbar.MaterialToolbar;

public class AiChatFragment extends Fragment {

    private AiChatViewModel viewModel;
    private AiMessageAdapter adapter;
    private EditText etInput;
    private RecyclerView rvMessages;
    private MaterialToolbar toolbar;

    // ── Service binding ──────────────────────────────────────────────────────

    private LlmService llmService;
    private boolean isBound = false;

    private final ServiceConnection serviceConnection = new ServiceConnection() {
        @Override
        public void onServiceConnected(ComponentName name, IBinder binder) {
            LlmService.LocalBinder lb = (LlmService.LocalBinder) binder;
            llmService = lb.getService();
            isBound    = true;
            viewModel.onServiceBound(llmService);
            toolbar.setSubtitle("Loading Phi-3 model...");
        }

        @Override
        public void onServiceDisconnected(ComponentName name) {
            llmService = null;
            isBound    = false;
            viewModel.onServiceUnbound();
            toolbar.setSubtitle("AI disconnected");
        }
    };

    // ── Lifecycle ────────────────────────────────────────────────────────────

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             ViewGroup container, Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_ai_chat, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        AppViewModelFactory factory =
                new AppViewModelFactory(requireActivity().getApplication());
        viewModel = new ViewModelProvider(requireActivity(), factory)
                .get(AiChatViewModel.class);

        toolbar = view.findViewById(R.id.toolbar);
        toolbar.setTitleTextColor(Color.WHITE);
        toolbar.setSubtitleTextColor(Color.parseColor("#B5D4F4"));
        toolbar.setSubtitle("Starting AI service...");
        toolbar.setNavigationIcon(R.drawable.ic_back);
        toolbar.setNavigationIconTint(Color.WHITE);
        toolbar.setNavigationOnClickListener(v ->
                Navigation.findNavController(view).navigateUp());

        // RecyclerView
        rvMessages = view.findViewById(R.id.rv_ai_messages);
        LinearLayoutManager llm = new LinearLayoutManager(requireContext());
        llm.setStackFromEnd(true);
        rvMessages.setLayoutManager(llm);
        adapter = new AiMessageAdapter();
        rvMessages.setAdapter(adapter);

        etInput = view.findViewById(R.id.et_ai_input);
        view.findViewById(R.id.btn_ai_send).setOnClickListener(v -> sendToAi());

        view.findViewById(R.id.btn_attach).setOnClickListener(v ->
                openImagePicker());

        buildChips(view.findViewById(R.id.chips_container));
        observeViewModel();

        // Start and bind the LLM foreground service
        bindLlmService();
    }

    @Override
    public void onDestroyView() {
        if (isBound) {
            requireContext().unbindService(serviceConnection);
            isBound = false;
        }
        super.onDestroyView();
    }

    // ── Service ──────────────────────────────────────────────────────────────

    private void bindLlmService() {
        Intent intent = new Intent(requireContext(), LlmService.class);
        // Start as foreground so it survives screen changes
        ContextCompat.startForegroundService(requireContext(), intent);
        requireContext().bindService(intent, serviceConnection, Context.BIND_AUTO_CREATE);
    }

    // ── Observers ────────────────────────────────────────────────────────────

    private void observeViewModel() {

        viewModel.getModelReady().observe(getViewLifecycleOwner(), ready -> {
            if (Boolean.TRUE.equals(ready)) {
                toolbar.setSubtitle("Phi-3 · ready · RAG active");
                if (adapter.getItemCount() == 0) {
                    adapter.addAiBubble("Hello! I can help with disaster safety " +
                            "procedures, emergency guidance, and document summarization. " +
                            "What do you need?");
                }
            }
        });

        viewModel.getIsLoading().observe(getViewLifecycleOwner(), loading -> {
            if (Boolean.TRUE.equals(loading)) {
                adapter.showTypingIndicator();
            }
        });

        viewModel.getStreamingText().observe(getViewLifecycleOwner(), text -> {
            if (text == null || text.isEmpty()) return;

            if (text.endsWith("\u0000")) {
                // Generation complete — finalise bubble
                String finalText = text.substring(0, text.length() - 1);
                adapter.finaliseStreamingBubble(finalText);
            } else {
                // Still streaming — update in place
                adapter.updateStreamingBubble(text);
            }
            rvMessages.scrollToPosition(adapter.getItemCount() - 1);
        });

        viewModel.getError().observe(getViewLifecycleOwner(), err -> {
            if (err != null && !err.isEmpty()) {
                adapter.hideTypingIndicator();
                Toast.makeText(requireContext(), err, Toast.LENGTH_LONG).show();
            }
        });
    }

    // ── UI actions ───────────────────────────────────────────────────────────

    private void sendToAi() {
        String q = etInput.getText().toString().trim();
        if (q.isEmpty()) return;
        adapter.addUserBubble(q);
        rvMessages.scrollToPosition(adapter.getItemCount() - 1);
        etInput.setText("");
        viewModel.ask(q);
    }

    private void openImagePicker() {
        Intent intent = new Intent(Intent.ACTION_PICK,
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        startActivityForResult(intent, 101);
    }

    @Override
    public void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == 101 && resultCode == Activity.RESULT_OK && data != null) {
            Uri imageUri = data.getData();
            // Show image in chat then ask AI to summarize
            adapter.addUserBubble("[Image attached]");
            viewModel.ask("Summarize and describe what you see in this image " +
                    "in the context of disaster safety.");
        }
    }

    private static final String[] SUGGESTIONS = {
            "Flash flood steps", "Forest fire SOP",
            "Earthquake first aid", "Cyclone shelter", "Summarize report"
    };

    private void buildChips(LinearLayout container) {
        int dp = (int) getResources().getDisplayMetrics().density;
        for (String s : SUGGESTIONS) {
            TextView chip = new TextView(requireContext());
            chip.setText(s);
            chip.setTextSize(12);
            chip.setTextColor(Color.parseColor("#5F5E5A"));
            chip.setBackground(ContextCompat.getDrawable(requireContext(), R.drawable.bg_chip));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, 0, 8 * dp, 0);
            chip.setLayoutParams(lp);
            chip.setPadding(14 * dp, 6 * dp, 14 * dp, 6 * dp);
            chip.setOnClickListener(v -> {
                etInput.setText(s);
                sendToAi();
            });
            container.addView(chip);
        }
    }
}