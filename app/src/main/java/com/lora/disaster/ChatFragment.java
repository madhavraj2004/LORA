package com.lora.disaster;

import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.appbar.MaterialToolbar;

public class ChatFragment extends Fragment {

    private ChatViewModel viewModel;
    private MessageAdapter adapter;
    private EditText etMessage;
    private RecyclerView rvMessages;
    private String conversationId;
    private String displayName;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             ViewGroup container, Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_chat, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // Get nav args
        conversationId = com.lora.disaster.ChatFragmentArgs.fromBundle(getArguments()).getConversationId();
        displayName    = com.lora.disaster.ChatFragmentArgs.fromBundle(getArguments()).getDisplayName();

        viewModel = new ViewModelProvider(requireActivity()).get(ChatViewModel.class);
        viewModel.setConversationId(conversationId);
        viewModel.markRead(conversationId);

        // Toolbar
        MaterialToolbar toolbar = view.findViewById(R.id.toolbar);
        toolbar.setTitle(displayName);
        toolbar.setTitleTextColor(Color.WHITE);
        toolbar.setSubtitle("GROUP".equals(conversationId) ? "All devices" : "Connected");
        toolbar.setSubtitleTextColor(Color.parseColor("#B5D4F4"));
        toolbar.setNavigationIcon(R.drawable.ic_back);
        toolbar.setNavigationIconTint(Color.WHITE);
        toolbar.setNavigationOnClickListener(v ->
                Navigation.findNavController(view).navigateUp());

        // RecyclerView
        rvMessages = view.findViewById(R.id.rv_messages);
        LinearLayoutManager llm = new LinearLayoutManager(requireContext());
        llm.setStackFromEnd(true);
        rvMessages.setLayoutManager(llm);
        adapter = new MessageAdapter();
        rvMessages.setAdapter(adapter);

        // Observe messages
        viewModel.getMessages().observe(getViewLifecycleOwner(), messages -> {
            adapter.submitList(messages);
            // Scroll to bottom on new message
            if (!messages.isEmpty()) {
                rvMessages.smoothScrollToPosition(messages.size() - 1);
            }
        });

        // Send button
        etMessage = view.findViewById(R.id.et_message);
        view.findViewById(R.id.btn_send).setOnClickListener(v -> sendMessage());

        // Enter key sends
        etMessage.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEND) {
                sendMessage();
                return true;
            }
            return false;
        });

        // Ask AI button
        view.findViewById(R.id.btn_ask_ai).setOnClickListener(v ->
                Navigation.findNavController(view).navigate(R.id.to_ai));

        // Broadcast button
        view.findViewById(R.id.btn_broadcast).setOnClickListener(v -> {
            String text = etMessage.getText().toString().trim();
            if (!text.isEmpty()) {
                viewModel.sendToGroup(text);
                etMessage.setText("");
                Toast.makeText(requireContext(),
                        "Sent to all connected devices", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void sendMessage() {
        String text = etMessage.getText().toString().trim();
        if (text.isEmpty()) return;
        viewModel.sendMessage(text);
        etMessage.setText("");
    }
}