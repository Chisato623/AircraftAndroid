package edu.hitsz.net;

import java.io.*;
import java.net.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;
import static edu.hitsz.net.Message.Type.*;

/** One reader, one periodic writer. UI and game threads only publish the latest score. */
public final class GameClient implements AutoCloseable {
    private final Socket socket = new Socket();
    private final AtomicBoolean closed = new AtomicBoolean();
    private final ScheduledExecutorService writer = Executors.newSingleThreadScheduledExecutor();
    private final Consumer<Message> listener;
    private volatile int score;
    private volatile boolean finished;
    private int sent, ticks;
    private boolean finishSent;

    public GameClient(Consumer<Message> listener) { this.listener = listener; }

    public void start(String host, int port, Message request) {
        new Thread(() -> {
            try {
                socket.connect(new InetSocketAddress(host, port), 5000);
                socket.setSoTimeout(10000);
                socket.setTcpNoDelay(true);
                DataOutputStream out = new DataOutputStream(new BufferedOutputStream(socket.getOutputStream()));
                request.write(out);
                if (request.type == JOIN)
                    writer.scheduleWithFixedDelay(() -> sendChanges(out), 100, 100, TimeUnit.MILLISECONDS);
                DataInputStream in = new DataInputStream(new BufferedInputStream(socket.getInputStream()));
                while (!closed.get()) {
                    Message event = Message.read(in);
                    if (event.type != PONG) listener.accept(event);
                    switch (event.type) {
                        case RESULT: case LEFT: case DUPLICATE: case BOARD: case ERROR: return;
                        default: break;
                    }
                }
            } catch (IOException | SecurityException | RejectedExecutionException e) {
                if (!closed.get()) listener.accept(new Message(ERROR));
            } finally { close(); }
        }, "AircraftNetwork").start();
    }

    public void updateScore(int value) { score = value; }
    public void finish(int value) { score = value; finished = true; }

    private void sendChanges(DataOutputStream out) {
        try {
            boolean done = finished;
            int latest = score;
            if (!finishSent && (done || latest != sent)) {
                new Message(done ? FINISH : SCORE, latest).write(out);
                sent = latest;
                finishSent = done;
            }
            if (++ticks == 20) {
                ticks = 0;
                new Message(PING).write(out);
            }
        } catch (IOException e) {
            // Wake the reader so it reports the connection failure exactly once.
            closeSocket();
        }
    }

    private void closeSocket() {
        try { socket.close(); } catch (IOException ignored) { }
    }

    @Override public void close() {
        if (closed.compareAndSet(false, true)) {
            writer.shutdownNow();
            closeSocket();
        }
    }
}
