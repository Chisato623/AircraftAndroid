package edu.hitsz.server;

import edu.hitsz.net.Message;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import static edu.hitsz.net.Message.Type.BOARD;

/** Only personal bests in the global top ten can affect future top tens. */
final class Ranking {
    private final Path file;
    private Message board = new Message(BOARD);

    Ranking(Path file) throws IOException {
        this.file = file;
        Files.createDirectories(file.toAbsolutePath().getParent());
        if (Files.exists(file)) {
            try (var in = new DataInputStream(Files.newInputStream(file))) {
                board = Message.read(in);
                if (board.type != BOARD) throw new IOException("Invalid ranking file");
            }
        }
    }

    Message top() { return board; }

    void save(int id, int score, int other, int otherScore) throws IOException {
        Map<Integer, Integer> best = new HashMap<>();
        for (int i = 0; i < board.size(); i += 2) best.put(board.get(i), board.get(i + 1));
        best.merge(id, score, Math::max);
        best.merge(other, otherScore, Math::max);
        int[] pairs = best.entrySet().stream()
                .sorted(Map.Entry.<Integer,Integer>comparingByValue().reversed()
                        .thenComparing(Map.Entry.comparingByKey()))
                .limit(Message.TOP)
                .flatMapToInt(e -> java.util.stream.IntStream.of(e.getKey(), e.getValue())).toArray();
        Message next = new Message(BOARD, pairs);
        Path temp = file.resolveSibling(file.getFileName() + ".tmp");
        try (var out = new DataOutputStream(Files.newOutputStream(temp))) { next.write(out); }
        Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        board = next;
    }
}
