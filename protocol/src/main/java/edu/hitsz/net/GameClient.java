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
    private final BlockingQueue<Message> commands = new ArrayBlockingQueue<>(16);
    private boolean playing;

    public GameClient(Consumer<Message> listener) { this.listener = listener; }

    public void start(String host, int port, Message request) {
        boolean room = request.type == HOST_ROOM || request.type == JOIN_ROOM;
        playing = request.type == JOIN;
        new Thread(() -> {
            try {
                socket.connect(new InetSocketAddress(host, port), 5000);
                socket.setSoTimeout(10000);
                socket.setTcpNoDelay(true);
                DataOutputStream out = new DataOutputStream(new BufferedOutputStream(socket.getOutputStream()));
                request.write(out);
                if (playing || room)
                    writer.scheduleWithFixedDelay(() -> sendChanges(out), 100, 100, TimeUnit.MILLISECONDS);
                DataInputStream in = new DataInputStream(new BufferedInputStream(socket.getInputStream()));
                while (!closed.get()) {
                    Message event = Message.read(in);
                    if (room && event.type == ROOM_START) resetRound(true);
                    if (room && event.type == RESULT) resetRound(false);
                    if (event.type != PONG) listener.accept(event);
                    switch (event.type) {
                        case RESULT: if (!room) return; break;
                        case ROOM_FULL: case WRONG_ROOM:
                        case LEFT: case DUPLICATE: case BOARD: case ERROR: return;
                        default: break;
                    }
                }
            } catch (IOException | SecurityException | RejectedExecutionException e) {
                if (!closed.get()) listener.accept(new Message(ERROR));
            } finally { close(); }
        }, "AircraftNetwork").start();
    }

    public void command(Message message) {
        if (!closed.get() && !commands.offer(message)) closeSocket();
    }

    private synchronized void resetRound(boolean active) {
        playing = active;
        score = sent = 0;
        finished = finishSent = false;
    }

    public synchronized void updateScore(int value) { if (playing && !finished) score = value; }
    public synchronized void finish(int value) { if (playing) { score = value; finished = true; } }

    private synchronized Message scoreChange() {
        if (!playing || finishSent || (!finished && score == sent)) return null;
        sent = score;
        finishSent = finished;
        return new Message(finished ? FINISH : SCORE, sent);
    }

    private void sendChanges(DataOutputStream out) {
        try {
            Message next;
            while ((next = commands.poll()) != null) next.write(out);
            Message change = scoreChange();
            if (change != null) change.write(out);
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
