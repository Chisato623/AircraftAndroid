package edu.hitsz.server;

import edu.hitsz.net.GameClient;
import edu.hitsz.net.Message;
import org.junit.*;
import org.junit.rules.TemporaryFolder;
import java.io.*;
import java.nio.file.Path;
import java.util.concurrent.*;
import static edu.hitsz.net.Message.Type.*;
import static org.junit.Assert.*;

public class GameServerTest {
    @Rule public TemporaryFolder folder = new TemporaryFolder();
    private GameServer server;
    private Path file;

    private void start(int seconds) throws IOException {
        file = folder.getRoot().toPath().resolve("top.bin");
        server = new GameServer(0, file, seconds);
        Thread.startVirtualThread(() -> {
            try { server.serve(); } catch (IOException e) { throw new UncheckedIOException(e); }
        });
    }

    @After public void stop() throws IOException { if (server != null) server.close(); }

    private class Peer implements AutoCloseable {
        final BlockingQueue<Message> events = new LinkedBlockingQueue<>();
        final GameClient client = new GameClient(events::add);

        Peer(int id) {
            client.start("127.0.0.1", server.port(), id < 0 ? new Message(RANK) : new Message(JOIN, id));
        }

        Message expect(Message.Type type, int... values) throws InterruptedException {
            Message m;
            do {
                m = events.poll(4, TimeUnit.SECONDS);
                assertNotNull("Timeout waiting for " + type, m);
            } while (m.type == CLOCK && type != CLOCK);
            assertEquals(type, m.type);
            assertEquals(values.length, m.size());
            for (int i = 0; i < values.length; i++) assertEquals(values[i], m.get(i));
            return m;
        }

        public void close() { client.close(); }
    }

    @Test public void twoWayScoringAndPersistentBoard() throws Exception {
        start(30);
        try (Peer a = new Peer(12)) {
            a.expect(WAIT);
            try (Peer b = new Peer(34)) {
                a.expect(START, 34, 30);
                b.expect(START, 12, 30);
                a.client.updateScore(100);
                b.expect(SCORE, 100);
                b.client.updateScore(200);
                a.expect(SCORE, 200);
                a.client.finish(120);
                b.expect(FINISH, 120);
                b.client.finish(240);
                a.expect(FINISH, 240);
                a.expect(RESULT, 120, 240);
                b.expect(RESULT, 240, 120);
            }
        }
        server.close();
        start(30);
        try (Peer reader = new Peer(-1)) { reader.expect(BOARD, 34, 240, 12, 120); }
    }

    @Test public void duplicateAndAbandonmentDoNotRank() throws Exception {
        start(30);
        try (Peer a = new Peer(1)) {
            a.expect(WAIT);
            try (Peer duplicate = new Peer(1)) { duplicate.expect(DUPLICATE); }
            try (Peer b = new Peer(2)) { b.expect(START, 1, 30); }
            a.expect(START, 2, 30);
            a.expect(LEFT);
        }
        try (Peer reader = new Peer(-1)) { reader.expect(BOARD); }
    }

    @Test public void deadlineSettlesLivePlayers() throws Exception {
        start(2);
        try (Peer a = new Peer(10)) {
            a.expect(WAIT);
            try (Peer b = new Peer(20)) {
                a.expect(START, 20, 2);
                b.expect(START, 10, 2);
                a.client.updateScore(50);
                b.expect(SCORE, 50);
                b.expect(RESULT, 0, 50);
                a.expect(RESULT, 50, 0);
            }
        }
    }

    @Test public void topTenKeepsBestAndBreaksTiesById() throws Exception {
        Ranking ranking = new Ranking(folder.getRoot().toPath().resolve("scores"));
        for (int i = 12; i > 0; i--) ranking.save(i, 100, 0, i);
        assertEquals(20, ranking.top().size());
        assertEquals(1, ranking.top().get(0));
        assertEquals(10, ranking.top().get(18));
        ranking.save(1, 20, 11, 300);
        assertEquals(11, ranking.top().get(0));
        assertEquals(100, ranking.top().get(3));
    }

    @Test public void oversizedFrameRejectedBeforeAllocation() {
        assertThrows(IOException.class, () -> Message.read(new DataInputStream(
                new ByteArrayInputStream(new byte[]{127, -1, -1, -1}))));
    }
}
