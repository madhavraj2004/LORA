package com.lora.disaster;

import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class PacketProtocol {

    // Packet format:
    // [0]      = type byte (DM/GROUP/ACK/CHUNK/CHUNK_END)
    // [1..6]   = sender ID (6 bytes, derived from BT address)
    // [7..12]  = target ID (6 bytes, all 0xFF = broadcast/group)
    // [13]     = chunk index (0-based)
    // [14]     = total chunks
    // [15..]   = payload

    private static final int HEADER_SIZE = 15;
    public static final byte[] BROADCAST_ID = {
            (byte)0xFF,(byte)0xFF,(byte)0xFF,
            (byte)0xFF,(byte)0xFF,(byte)0xFF
    };

    public static List<byte[]> buildPackets(
            byte type,
            byte[] senderId,
            byte[] targetId,
            String message) {

        byte[] msgBytes = message.getBytes(StandardCharsets.UTF_8);
        int payloadMax = BleConstants.MAX_PACKET_PAYLOAD - HEADER_SIZE;
        int totalChunks = (int) Math.ceil((double) msgBytes.length / payloadMax);
        List<byte[]> packets = new ArrayList<>();

        for (int i = 0; i < totalChunks; i++) {
            int start = i * payloadMax;
            int end = Math.min(start + payloadMax, msgBytes.length);
            byte[] chunk = Arrays.copyOfRange(msgBytes, start, end);

            ByteBuffer buf = ByteBuffer.allocate(HEADER_SIZE + chunk.length);
            buf.put(totalChunks == 1 ? type : (i == totalChunks - 1 ? BleConstants.TYPE_CHUNK_END : BleConstants.TYPE_CHUNK));
            buf.put(senderId, 0, 6);
            buf.put(targetId, 0, 6);
            buf.put((byte) i);
            buf.put((byte) totalChunks);
            buf.put(chunk);
            packets.add(buf.array());
        }
        return packets;
    }

    // Returns reassembled message string, or null if not yet complete
    public static String reassemble(List<byte[]> chunks) {
        if (chunks.isEmpty()) return null;
        // Sort by chunk index (byte 13)
        chunks.sort((a, b) -> Byte.compare(a[13], b[13]));
        byte total = chunks.get(0)[14];
        if (chunks.size() < total) return null;

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        for (byte[] c : chunks) {
            out.write(c, HEADER_SIZE, c.length - HEADER_SIZE);
        }
        return out.toString(StandardCharsets.UTF_8);
    }

    public static byte[] extractSenderId(byte[] packet) {
        return Arrays.copyOfRange(packet, 1, 7);
    }

    public static byte[] extractTargetId(byte[] packet) {
        return Arrays.copyOfRange(packet, 7, 13);
    }

    public static boolean isGroup(byte[] packet) {
        return Arrays.equals(extractTargetId(packet), BROADCAST_ID);
    }

    public static String macFromId(byte[] id) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < id.length; i++) {
            if (i > 0) sb.append(":");
            sb.append(String.format("%02X", id[i]));
        }
        return sb.toString();
    }
}