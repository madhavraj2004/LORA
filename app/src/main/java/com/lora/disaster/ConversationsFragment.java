package com.lora.disaster;

import android.app.Application;
import android.graphics.Color;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.appbar.MaterialToolbar;

public class ConversationsFragment extends Fragment {

    private ConversationsViewModel viewModel;
    private ConversationAdapter adapter;
    private NavController navController;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             ViewGroup container, Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_conversations, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        navController = Navigation.findNavController(view);
        AppViewModelFactory factory =
                new AppViewModelFactory(requireActivity().getApplication());

        viewModel = new ViewModelProvider(requireActivity(), factory)
                .get(ConversationsViewModel.class);

        // Toolbar
        MaterialToolbar toolbar = view.findViewById(R.id.toolbar);
        toolbar.setTitle("LoRa Messenger");
        toolbar.setTitleTextColor(Color.WHITE);
        toolbar.inflateMenu(R.menu.menu_conversations);
        toolbar.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == R.id.action_discover) {
                navController.navigate(R.id.to_discovery);
                return true;
            }
            return false;
        });

        // RecyclerView
        RecyclerView rv = view.findViewById(R.id.rv_conversations);
        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new ConversationAdapter(this::onConversationClick);
        rv.setAdapter(adapter);

        // Search filter
        EditText search = view.findViewById(R.id.search_input);
        search.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int st, int c, int a) {}
            public void onTextChanged(CharSequence s, int st, int b, int c) {
                adapter.filter(s.toString());
            }
            public void afterTextChanged(Editable s) {}
        });

        // FAB — new chat goes to discovery
        view.findViewById(R.id.fab_new_chat).setOnClickListener(
                v -> navController.navigate(R.id.to_discovery));

        // Observe conversations from Room DB
        viewModel.getAllConversations().observe(getViewLifecycleOwner(), list -> {
            adapter.submitList(list);
            // Update subtitle with connected device count
            int connected = viewModel.getConnectedCount();
            toolbar.setSubtitle(connected + " device" + (connected != 1 ? "s" : "") + " connected");
        });

        // Observe connected device count changes
        viewModel.getConnectedCount$().observe(getViewLifecycleOwner(), count -> {
            toolbar.setSubtitle(count + " device" + (count != 1 ? "s" : "") + " connected");
        });

        // Add fixed AI conversation row at top
        viewModel.ensureAiConversation();
    }

    private void onConversationClick(ConversationEntity conv) {
        if ("AI".equals(conv.conversationId)) {
            navController.navigate(R.id.to_ai);
        } else {
            Bundle args = new Bundle();
            args.putString("conversationId", conv.conversationId);
            args.putString("displayName", conv.displayName);
            navController.navigate(R.id.to_chat, args);
        }
    }
}
