package com.lora.disaster;

public class BleConstants {

    // ✅ ESP32 Nordic UART Service (matches your MicroPython code)
    public static final String SERVICE_UUID =
            "6E400001-B5A3-F393-E0A9-E50E24DCCA9E";

    // TX = ESP32 → Android (NOTIFY)
    public static final String CHAR_TX_UUID =
            "6E400003-B5A3-F393-E0A9-E50E24DCCA9E";

    // RX = Android → ESP32 (WRITE)
    public static final String CHAR_RX_UUID =
            "6E400002-B5A3-F393-E0A9-E50E24DCCA9E";



    // Packet types (your protocol)
    public static final byte TYPE_DM        = 0x01;
    public static final byte TYPE_GROUP     = 0x02;
    public static final byte TYPE_ACK       = 0x03;
    public static final byte TYPE_CHUNK     = 0x04;
    public static final byte TYPE_CHUNK_END = 0x05;

    // MTU payload (ESP32 set to 128 → safe ~120)
    public static final int MAX_PACKET_PAYLOAD = 120;
}