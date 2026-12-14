package edu.hitsz.server;

import edu.hitsz.net.Message;
import java.io.*;
import java.net.*;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.*;
import static edu.hitsz.net.Message.Type.*;

public final class GameServer implements AutoCloseable {
    private final ServerSocket server;
    private final Ranking ranking;
    private final int duration;
    private final ScheduledExecutorService timer = Executors.newSingleThreadScheduledExecutor();
    private final Set<Socket> sockets = ConcurrentHashMap.newKeySet();
    private final Map<Integer, Player> online = new HashMap<>();
    private Player waiting;

    GameServer(int port, Path file, int duration) throws IOException {
        this.duration = duration;
        ranking = new Ranking(file);
        server = new ServerSocket(port);
    }

    int port() { return server.getLocalPort(); }

    void serve() throws IOException {
        while (!server.isClosed()) {
            Socket socket;
            try { socket = server.accept(); }
            catch (SocketException e) {
                if (server.isClosed()) return;
                throw e;
            }
            sockets.add(socket);
            Thread.startVirtualThread(() -> new Player(socket).run());
        }
    }

    private final class Player {
        final Socket socket;
        final BlockingQueue<Message> outgoing = new ArrayBlockingQueue<>(64);
        int id = -1, score;
        boolean finished, terminal;
        Player rival;
        long deadline;
        ScheduledFuture<?> clock;

        Player(Socket socket) { this.socket = socket; }

        void send(Message message) {
            if (!outgoing.offer(message)) disconnect();
        }

        void end(Message message) {
            terminal = true;
            online.remove(id, this);
            if (waiting == this) waiting = null;
            if (clock != null) clock.cancel(false);
            rival = null;
            send(message);
        }

        void disconnect() {
            try { socket.close(); } catch (IOException ignored) { }
        }

        void run() {
            try (socket) {
                socket.setSoTimeout(10000);
                socket.setTcpNoDelay(true);
                var in = new DataInputStream(new BufferedInputStream(socket.getInputStream()));
                var out = new DataOutputStream(new BufferedOutputStream(socket.getOutputStream()));
                Thread writer = Thread.startVirtualThread(() -> writeLoop(out));
                try {
                    while (true) receive(this, Message.read(in));
                } finally {
                    writer.interrupt();
                }
            } catch (IOException ignored) {
                // EOF, timeout and malformed frames all leave the match.
            } finally {
                leave(this);
                sockets.remove(socket);
            }
        }

        void writeLoop(DataOutputStream out) {
            try {
                while (true) {
                    Message message = outgoing.take();
                    message.write(out);
                    switch (message.type) {
                        case RESULT, BOARD, DUPLICATE, LEFT, ERROR -> { return; }
                        default -> { }
                    }
                }
            } catch (InterruptedException | IOException ignored) {
                // Reader closed or peer disconnected.
            } finally { disconnect(); }
        }
    }

    // Only the match state is shared. Each connection has a separate socket writer.
    private synchronized void receive(Player p, Message m) throws IOException {
        if (p.terminal) return;
        if (p.id < 0) {
            if (m.type == RANK) { p.end(ranking.top()); return; }
            if (m.type != JOIN || m.get(0) < 0) throw new IOException("Expected player ID");
            join(p, m.get(0));
            return;
        }
        if (m.type == PING) { p.send(new Message(PONG)); return; }
        if ((m.type != SCORE && m.type != FINISH) || p.rival == null || p.finished || m.get(0) < p.score)
            throw new IOException("Invalid score update");
        if (System.nanoTime() - p.deadline >= 0) { settle(p); return; }
        p.score = m.get(0);
        p.finished = m.type == FINISH;
        p.rival.send(m);
        if (p.finished && p.rival.finished) settle(p);
    }

    private void join(Player p, int id) {
        if (online.putIfAbsent(id, p) != null) { p.end(new Message(DUPLICATE)); return; }
        p.id = id;
        if (waiting == null) {
            waiting = p;
            p.send(new Message(WAIT));
            return;
        }
        Player other = waiting;
        waiting = null;
        p.rival = other;
        other.rival = p;
        p.deadline = other.deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(duration);
        p.send(new Message(START, other.id, duration));
        other.send(new Message(START, p.id, duration));
        p.clock = other.clock = timer.scheduleAtFixedRate(() -> tick(p), 1, 1, TimeUnit.SECONDS);
    }

    private synchronized void tick(Player p) {
        if (p.terminal) return;
        long left = p.deadline - System.nanoTime();
        if (left <= 0) { settle(p); return; }
        Message time = new Message(CLOCK, (int) Math.ceil(left / 1e9));
        p.send(time);
        p.rival.send(time);
    }

    private void settle(Player p) {
        Player other = p.rival;
        try {
            ranking.save(p.id, p.score, other.id, other.score);
            p.end(new Message(RESULT, p.score, other.score));
            other.end(new Message(RESULT, other.score, p.score));
        } catch (IOException e) {
            System.err.println("Ranking save failed: " + e);
            p.end(new Message(ERROR));
            other.end(new Message(ERROR));
        }
    }

    private synchronized void leave(Player p) {
        if (p.terminal) return;
        if (waiting == p) waiting = null;
        online.remove(p.id, p);
        p.terminal = true;
        if (p.rival != null) p.rival.end(new Message(LEFT));
    }

    @Override public void close() throws IOException {
        server.close();
        timer.shutdownNow();
        for (Socket socket : sockets) socket.close();
    }

    public static void main(String[] args) throws IOException {
        int port = args.length == 0 ? Message.PORT : Integer.parseInt(args[0]);
        try (var server = new GameServer(port, Path.of("data", "top10.bin"), 180)) {
            System.out.println("Aircraft TCP server listening on port " + server.port());
            server.serve();
        }
    }
}
