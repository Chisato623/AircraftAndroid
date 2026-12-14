package edu.hitsz.server;

import edu.hitsz.net.GameClient;
import edu.hitsz.net.Message;
import edu.hitsz.net.RoomServer;
import org.junit.Test;
import java.util.concurrent.*;
import static edu.hitsz.net.Message.Type.*;
import static org.junit.Assert.*;

public class RoomServerTest {
    private static final class Phone implements AutoCloseable {
        final BlockingQueue<Message> events = new LinkedBlockingQueue<>();
        final GameClient client = new GameClient(events::add);
        Phone(RoomServer room, Message request) {
            client.start("127.0.0.1", room.port(), request);
        }
        Message expect(Message.Type type) throws Exception {
            Message event = events.poll(5, TimeUnit.SECONDS);
            assertNotNull("Missing " + type, event);
            assertEquals(type, event.type);
            return event;
        }
        void send(Message.Type type, int... payload) {
            client.command(new Message(type, payload));
        }
        public void close() { client.close(); }
    }

    @Test public void validatesRoomsAndReleasesGuestSlot() throws Exception {
        try (RoomServer room = new RoomServer(); Phone host = new Phone(room, room.hostRequest(1))) {
            assertEquals(-1, host.expect(ROOM_INFO).get(1));
            try (Phone wrong = new Phone(room, new Message(JOIN_ROOM, 2, 0));
                 Phone duplicate = new Phone(room, new Message(JOIN_ROOM, 1, room.code()))) {
                wrong.expect(WRONG_ROOM);
                duplicate.expect(DUPLICATE);
            }
            try (Phone guest = new Phone(room, new Message(JOIN_ROOM, 2, room.code()))) {
                guest.expect(ROOM_INFO);
                assertEquals(2, host.expect(ROOM_INFO).get(1));
                try (Phone extra = new Phone(room, new Message(JOIN_ROOM, 3, room.code()))) {
                    extra.expect(ROOM_FULL);
                }
            }
            assertEquals(-1, host.expect(ROOM_INFO).get(1));
        }
    }

    @Test public void survivalWaitsForBothDeathsAndKeepsFirstPlayersHigherScore() throws Exception {
        try (RoomServer room = new RoomServer(); Phone host = new Phone(room, room.hostRequest(1))) {
            host.expect(ROOM_INFO);
            try (Phone guest = new Phone(room, new Message(JOIN_ROOM, 2, room.code()))) {
                host.expect(ROOM_INFO);
                guest.expect(ROOM_INFO);
                host.send(CONFIG, 1, Message.SURVIVAL);
                assertEquals(Message.SURVIVAL, host.expect(ROOM_INFO).get(4));
                assertEquals(Message.SURVIVAL, guest.expect(ROOM_INFO).get(4));
                guest.send(READY, 1);
                host.expect(ROOM_INFO);
                guest.expect(ROOM_INFO);
                host.send(BEGIN);
                for (int i = 3; i > 0; i--) {
                    assertEquals(i, host.expect(COUNTDOWN).get(0));
                    assertEquals(i, guest.expect(COUNTDOWN).get(0));
                }
                assertEquals(Message.SURVIVAL, host.expect(ROOM_START).get(1));
                assertEquals(Message.SURVIVAL, guest.expect(ROOM_START).get(1));
                guest.client.finish(100);
                assertEquals(100, host.expect(FINISH).get(0));
                assertNull("Unexpected clock or result", host.events.poll(1300, TimeUnit.MILLISECONDS));
                host.client.updateScore(50);
                assertEquals(50, guest.expect(SCORE).get(0));
                host.client.finish(80);
                guest.expect(FINISH);
                Message result = guest.expect(RESULT);
                assertEquals(100, result.get(0));
                assertEquals(80, result.get(1));
                assertEquals(100, host.expect(RESULT).get(1));
            }
        }
    }

    @Test public void twoRoundsWithOneConnectionAndSynchronizedSeed() throws Exception {
        try (RoomServer room = new RoomServer(); Phone host = new Phone(room, room.hostRequest(10))) {
            host.expect(ROOM_INFO);
            try (Phone guest = new Phone(room, new Message(JOIN_ROOM, 20, room.code()))) {
                host.expect(ROOM_INFO);
                guest.expect(ROOM_INFO);
                host.send(BEGIN);
                assertEquals(0, host.expect(ROOM_INFO).get(2));
                guest.expect(ROOM_INFO);
                guest.send(READY, 1);
                host.expect(ROOM_INFO);
                guest.expect(ROOM_INFO);
                host.send(CONFIG, 2, 60);
                assertEquals(0, guest.expect(ROOM_INFO).get(2));
                host.expect(ROOM_INFO);
                for (int round = 0; round < 2; round++) {
                    guest.send(READY, 1);
                    assertEquals(1, host.expect(ROOM_INFO).get(2));
                    guest.expect(ROOM_INFO);
                    host.send(BEGIN);
                    for (int i = 3; i > 0; i--) {
                        assertEquals(i, host.expect(COUNTDOWN).get(0));
                        assertEquals(i, guest.expect(COUNTDOWN).get(0));
                    }
                    Message start = host.expect(ROOM_START);
                    assertEquals(60, start.get(1));
                    assertEquals(2, start.get(2));
                    assertEquals(start.get(3), guest.expect(ROOM_START).get(3));
                    host.client.updateScore(20);
                    assertEquals(20, guest.expect(SCORE).get(0));
                    guest.client.finish(10);
                    host.expect(FINISH);
                    host.client.finish(30);
                    guest.expect(FINISH);
                    assertEquals(30, guest.expect(RESULT).get(1));
                    assertEquals(30, host.expect(RESULT).get(0));
                    host.send(REMATCH);
                    guest.send(REMATCH);
                    assertEquals(0, host.expect(ROOM_INFO).get(2));
                    guest.expect(ROOM_INFO);
                }
            }
        }
    }
}
