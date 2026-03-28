package com.lora.disaster;

import android.bluetooth.BluetoothAdapter;
import android.content.Context;

import androidx.lifecycle.LiveData;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ConversationRepository {

    private final MessageDao messageDao;
    private final ConversationDao conversationDao;
    private final BleManager bleManager;
    private final String myMac;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    public ConversationRepository(Context ctx, BleManager ble, AppDatabase db) {
        this.messageDao      = db.messageDao();
        this.conversationDao = db.conversationDao();
        this.bleManager      = ble;
        this.myMac           = getMyMac();

        // Listen for all incoming BLE messages globally
        bleManager.getIncomingMessages().observeForever(this::handleIncoming);
    }

    // ── Send ─────────────────────────────────────────────────────────────────

    public void sendDirect(String targetMac, String text) {
        bleManager.sendDirect(targetMac, myMac, text);
        persistMessage(targetMac, myMac, text, true, false);
    }

    public void sendGroup(String text) {
        bleManager.sendGroup(myMac, text);
        persistMessage("GROUP", myMac, text, true, true);
    }

    // ── Receive ──────────────────────────────────────────────────────────────

    private void handleIncoming(BleManager.IncomingMessage msg) {
        String convId = msg.isGroup ? "GROUP" : msg.senderMac;
        persistMessage(convId, msg.senderMac, msg.text, false, msg.isGroup);
    }

    // ── Persist ──────────────────────────────────────────────────────────────

    private void persistMessage(String convId, String sender,
                                String text, boolean outgoing, boolean isGroup) {
        executor.execute(() -> {
            // Save message
            MessageEntity m = new MessageEntity();
            m.conversationId = convId;
            m.senderMac      = sender;
            m.text           = text;
            m.timestamp      = System.currentTimeMillis();
            m.isOutgoing     = outgoing;
            m.isGroup        = isGroup;
            m.acked          = outgoing; // optimistic ack for sent messages
            messageDao.insert(m);

            // Upsert conversation summary
            ConversationEntity conv = new ConversationEntity();
            conv.conversationId = convId;
            conv.displayName    = isGroup ? "Group broadcast"
                    : ("AI".equals(convId) ? "Disaster AI" : sender);
            conv.lastMessage    = text;
            conv.lastTimestamp  = m.timestamp;
            conv.isGroup        = isGroup;
            conv.unreadCount    = outgoing ? 0 : 1;
            conversationDao.upsert(conv);
        });
    }

    public void ensureConversation(String id, String name, String hint) {
        executor.execute(() -> {
            ConversationEntity existing = conversationDao.getById(id);
            if (existing == null) {
                ConversationEntity c = new ConversationEntity();
                c.conversationId = id;
                c.displayName    = name;
                c.lastMessage    = hint;
                c.lastTimestamp  = System.currentTimeMillis();
                c.unreadCount    = 0;
                conversationDao.upsert(c);
            }
        });
    }

    public void markRead(String convId) {
        executor.execute(() -> conversationDao.clearUnread(convId));
    }

    public LiveData<List<MessageEntity>> getMessages(String convId) {
        return messageDao.getMessages(convId);
    }

    public LiveData<List<ConversationEntity>> getAllConversations() {
        return conversationDao.getAllConversations();
    }

    private String getMyMac() {
        BluetoothAdapter adapter = BluetoothAdapter.getDefaultAdapter();
        return adapter != null ? adapter.getAddress() : "00:00:00:00:00:00";
    }
}