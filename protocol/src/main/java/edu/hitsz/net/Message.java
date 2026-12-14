package edu.hitsz.net;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

/** A connection handles one match or one ranking request. Length excludes itself. */
public final class Message {
    public static final int PORT = 9527;
    public static final int TOP = 10;
    public enum Type {
        JOIN(1, 1), WAIT(2, 0), START(3, 2), SCORE(4, 1), FINISH(5, 1),
        CLOCK(6, 1), RESULT(7, 2), LEFT(8, 0), DUPLICATE(9, 0),
        RANK(10, 0), BOARD(11, -1), PING(12, 0), PONG(13, 0), ERROR(14, 0);

        final int code, count;
        Type(int code, int count) { this.code = code; this.count = count; }
    }

    public final Type type;
    private final int[] values;

    public Message(Type type, int... values) {
        if (!valid(type, values.length)) throw new IllegalArgumentException("Invalid payload");
        this.type = type;
        this.values = values.clone();
    }

    private static boolean valid(Type type, int count) {
        return type == Type.BOARD ? count <= TOP * 2 && count % 2 == 0 : count == type.count;
    }

    public int get(int index) { return values[index]; }
    public int size() { return values.length; }

    public void write(DataOutputStream out) throws IOException {
        out.writeInt(1 + 4 * values.length);
        out.writeByte(type.code);
        for (int value : values) out.writeInt(value);
        out.flush();
    }

    public static Message read(DataInputStream in) throws IOException {
        int length = in.readInt();
        if (length < 1 || length > 1 + TOP * 8 || length % 4 != 1)
            throw new IOException("Invalid frame length");
        int code = in.readUnsignedByte();
        int count = length / 4;
        for (Type type : Type.values()) {
            if (type.code != code || !valid(type, count)) continue;
            int[] payload = new int[count];
            for (int i = 0; i < count; i++) payload[i] = in.readInt();
            return new Message(type, payload);
        }
        throw new IOException("Invalid message");
    }
}
