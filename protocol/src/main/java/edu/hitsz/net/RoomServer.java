package edu.hitsz.net;

import java.io.*;
import java.net.*;
import java.security.SecureRandom;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.*;
import static edu.hitsz.net.Message.Type.*;

/** One phone hosts one room. Socket I/O stays outside the room state lock. */
public final class RoomServer implements AutoCloseable {
    private enum Phase { LOBBY, COUNTDOWN, PLAYING, RESULT }
    private final SecureRandom random = new SecureRandom();
    private final int code = 1000 + random.nextInt(9000);
    private final int ownerKey = random.nextInt();
    private final ServerSocket socket = new ServerSocket(0);
    private final ScheduledExecutorService timer = Executors.newSingleThreadScheduledExecutor();
    private final Set<Peer> peers = new HashSet<>();
    private Peer host, guest;
    private Phase phase = Phase.LOBBY;
    private int level = 1, duration = 180;
    private long deadline;
    private int lastSeconds;
    private boolean ready;
    private ScheduledFuture<?> ticker;

    public RoomServer() throws IOException {
        new Thread(this::accept, "RoomAccept").start();
    }

    public int code() { return code; }
    public int port() { return socket.getLocalPort(); }
    public Message hostRequest(int id) { return new Message(HOST_ROOM, id, ownerKey); }

    private void accept() {
        try {
            while (!socket.isClosed()) {
                Peer peer = new Peer(socket.accept());
                synchronized (this) {
                    if (socket.isClosed() || peers.size() >= 6) {
                        peer.close();
                        continue;
                    }
                    peers.add(peer);
                }
                new Thread(peer::read, "RoomRead").start();
            }
        } catch (IOException e) { close(); }
    }

    private final class Peer {
        final Socket connection;
        final BlockingQueue<Message> queue = new ArrayBlockingQueue<>(32);
        int id = -1, score;
        boolean done, again, ending;

        Peer(Socket connection) { this.connection = connection; }
        void close() { try { connection.close(); } catch (IOException ignored) { } }
        void send(Message event) { if (!ending && !queue.offer(event)) close(); }
        void end(Message.Type type) { send(new Message(type)); ending = true; }

        void read() {
            Thread writer = new Thread(this::write, "RoomWrite");
            try {
                connection.setSoTimeout(10000);
                connection.setTcpNoDelay(true);
                DataInputStream in = new DataInputStream(new BufferedInputStream(connection.getInputStream()));
                writer.start();
                while (!connection.isClosed()) receive(this, Message.read(in));
            } catch (IOException ignored) {
                // A timeout, EOF and invalid frames all remove the peer.
            } finally {
                close();
                writer.interrupt();
                leave(this);
            }
        }

        void write() {
            try {
                DataOutputStream out = new DataOutputStream(connection.getOutputStream());
                while (true) {
                    Message m = queue.take();
                    m.write(out);
                    switch (m.type) {
                        case DUPLICATE: case ROOM_FULL: case WRONG_ROOM: case ERROR: case LEFT: return;
                        default: break;
                    }
                }
            } catch (IOException | InterruptedException ignored) {
            } finally { close(); }
        }
    }

    private synchronized void receive(Peer p, Message m) {
        if (p.ending || socket.isClosed()) return;
        if (p.id < 0) {
            if ((m.type != HOST_ROOM && m.type != JOIN_ROOM) || m.get(0) < 0) {
                p.end(ERROR);
                return;
            }
            if (m.type == HOST_ROOM) {
                if (!p.connection.getInetAddress().isLoopbackAddress() || m.get(1) != ownerKey || host != null) {
                    p.end(ERROR);
                    return;
                }
                host = p;
            } else {
                if (m.get(1) != code || host == null) { p.end(WRONG_ROOM); return; }
                if (guest != null || phase != Phase.LOBBY) { p.end(ROOM_FULL); return; }
                if (m.get(0) == host.id) { p.end(DUPLICATE); return; }
                guest = p;
            }
            p.id = m.get(0);
            info();
            return;
        }
        if (m.type == PING) { p.send(new Message(PONG)); return; }
        if (phase == Phase.LOBBY) {
            if (p == guest && m.type == READY) ready = m.get(0) == 1;
            else if (p == host && m.type == CONFIG) {
                int difficulty = m.get(0), seconds = m.get(1);
                if (difficulty < 0 || difficulty > 2) return;
                if (seconds != Message.SURVIVAL && seconds != 60 && seconds != 120 && seconds != 180) return;
                level = difficulty;
                duration = seconds;
                ready = false;
            } else if (p == host && m.type == BEGIN && guest != null && ready) {
                phase = Phase.COUNTDOWN;
                deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(3);
                lastSeconds = 3;
                both(new Message(COUNTDOWN, lastSeconds));
                ticker = timer.scheduleAtFixedRate(this::tick, 100, 100, TimeUnit.MILLISECONDS);
                return;
            }
            info();
        } else if (phase == Phase.PLAYING && (m.type == SCORE || m.type == FINISH)) {
            if (duration != Message.SURVIVAL && System.nanoTime() - deadline >= 0) { settle(); return; }
            if (p.done || m.get(0) < p.score) return;
            p.score = m.get(0);
            p.done = m.type == FINISH;
            (p == host ? guest : host).send(m);
            if (host.done && guest.done) settle();
        } else if (phase == Phase.RESULT && m.type == REMATCH) {
            p.again = true;
            if (host.again && guest.again) {
                phase = Phase.LOBBY;
                ready = false;
                info();
            }
        }
    }

    private void both(Message m) {
        host.send(m);
        if (guest != null) guest.send(m);
    }

    private void info() {
        both(new Message(ROOM_INFO, host.id, guest == null ? -1 : guest.id, ready ? 1 : 0, level, duration));
    }

    private synchronized void tick() {
        if (socket.isClosed() || host == null || guest == null) return;
        int left = (int) Math.ceil((deadline - System.nanoTime()) / 1e9);
        if (left == lastSeconds) return;
        lastSeconds = left;
        if (phase == Phase.COUNTDOWN) {
            if (left > 0) { both(new Message(COUNTDOWN, left)); return; }
            phase = Phase.PLAYING;
            host.score = guest.score = 0;
            host.done = guest.done = host.again = guest.again = false;
            int seed = random.nextInt();
            if (duration == Message.SURVIVAL) {
                // Only the pre-game countdown is timed. Both FINISH messages settle the round.
                ticker.cancel(false);
            } else {
                lastSeconds = duration;
                deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(duration);
            }
            host.send(new Message(ROOM_START, guest.id, duration, level, seed));
            guest.send(new Message(ROOM_START, host.id, duration, level, seed));
        } else if (phase == Phase.PLAYING) {
            if (left <= 0) settle();
            else both(new Message(CLOCK, left));
        }
    }

    private void settle() {
        ticker.cancel(false);
        phase = Phase.RESULT;
        host.send(new Message(RESULT, host.score, guest.score));
        guest.send(new Message(RESULT, guest.score, host.score));
    }

    private synchronized void leave(Peer p) {
        peers.remove(p);
        if (socket.isClosed()) return;
        if (p == host) {
            host = null;
            if (ticker != null) ticker.cancel(false);
            if (guest != null) guest.end(LEFT);
        } else if (p == guest) {
            guest = null;
            ready = false;
            if (ticker != null) ticker.cancel(false);
            if (host != null) {
                if (phase == Phase.LOBBY) info();
                else host.end(LEFT);
            }
        }
    }

    @Override public synchronized void close() {
        try { socket.close(); } catch (IOException ignored) { }
        timer.shutdownNow();
        for (Peer p : peers) p.close();
    }
}
