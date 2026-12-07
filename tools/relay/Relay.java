import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStreamWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Pattern;

/**
 * DeathCam ghost relay. Run it on any machine with Java 17 or newer:
 *
 *     java Relay.java 25599
 *
 * and open that TCP port. It only forwards each player's ghost position, look direction, pose and held item to the
 * other DeathCam users on the same Minecraft server address. It stores nothing and never talks to Minecraft servers.
 */
public class Relay {
    static final int MAX_CONNECTIONS = 1000, MAX_PER_ROOM = 64, MAX_LINE = 300, MAX_MESSAGES_PER_SECOND = 40;
    static final Pattern ROOM = Pattern.compile("[a-z0-9._:-]{1,100}");
    static final Pattern NAME = Pattern.compile("[A-Za-z0-9_]{1,16}");
    static final Pattern ITEM = Pattern.compile("[a-z0-9_.:/-]{1,64}");

    static final Map<String, Set<Client>> rooms = new ConcurrentHashMap<>();
    static final AtomicInteger connections = new AtomicInteger();

    static final class Client {
        final Socket socket;
        final BufferedWriter out;
        String room, uuid, name;
        boolean ghost;
        long windowStart;
        int windowCount;

        Client(Socket socket) throws IOException {
            this.socket = socket;
            this.out = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8));
        }

        synchronized void send(String line) {
            try {
                out.write(line);
                out.write('\n');
                out.flush();
            } catch (IOException e) {
                try { socket.close(); } catch (IOException ignored) { }
            }
        }
    }

    public static void main(String[] args) throws IOException {
        int port = args.length > 0 ? Integer.parseInt(args[0]) : 25599;
        try (ServerSocket server = new ServerSocket(port)) {
            System.out.println("DeathCam relay listening on port " + port);
            while (true) {
                Socket s = server.accept();
                if (connections.incrementAndGet() > MAX_CONNECTIONS) {
                    connections.decrementAndGet();
                    s.close();
                    continue;
                }
                Thread t = new Thread(() -> handle(s), "client");
                t.setDaemon(true);
                t.start();
            }
        }
    }

    static void handle(Socket s) {
        Client c = null;
        try {
            s.setSoTimeout(60_000); // clients send a keep-alive every 20 seconds
            s.setTcpNoDelay(true);
            InputStream in = s.getInputStream();
            c = new Client(s);

            String hello = readLine(in);
            if (hello == null) return;
            String[] h = hello.split(" ");
            if (h.length != 4 || !h[0].equals("HELLO") || !ROOM.matcher(h[1]).matches() || !NAME.matcher(h[3]).matches()) return;
            UUID.fromString(h[2]);
            c.room = h[1];
            c.uuid = h[2].toLowerCase(Locale.ROOT);
            c.name = h[3];
            Set<Client> room = rooms.computeIfAbsent(c.room, k -> ConcurrentHashMap.newKeySet());
            if (room.size() >= MAX_PER_ROOM) return;
            room.add(c);
            // tell the newcomer nothing: ghosts appear as their owners send their next update

            for (String line; (line = readLine(in)) != null; ) {
                long now = System.currentTimeMillis();
                if (now - c.windowStart > 1000) { c.windowStart = now; c.windowCount = 0; }
                if (++c.windowCount > MAX_MESSAGES_PER_SECOND) continue;
                if (line.equals("K")) continue;
                if (line.equals("X")) {
                    if (c.ghost) { c.ghost = false; broadcast(c, "L " + c.uuid); }
                    continue;
                }
                String[] t = line.split(" ");
                if (t.length != 8 || !t[0].equals("P")) continue;
                try {
                    double x = Double.parseDouble(t[1]), y = Double.parseDouble(t[2]), z = Double.parseDouble(t[3]);
                    double yaw = Double.parseDouble(t[4]), pitch = Double.parseDouble(t[5]);
                    int flags = Integer.parseInt(t[6]);
                    if (!Double.isFinite(x + y + z + yaw + pitch) || Math.abs(x) > 3.0E7 || Math.abs(z) > 3.0E7 || Math.abs(y) > 1.0E5) continue;
                    if (flags < 0 || flags > 7) continue;
                    if (!t[7].equals("-") && !ITEM.matcher(t[7]).matches()) continue;
                    c.ghost = true;
                    // rebuilt from the parsed values, so nothing unchecked is ever forwarded
                    broadcast(c, String.format(Locale.ROOT, "P %s %s %.2f %.2f %.2f %.1f %.1f %d %s", c.uuid, c.name, x, y, z, yaw, pitch, flags, t[7]));
                } catch (NumberFormatException ignored) { /* skip the bad line */ }
            }
        } catch (IOException | IllegalArgumentException ignored) {
            // disconnect or bad hello
        } finally {
            connections.decrementAndGet();
            if (c != null && c.room != null) {
                Set<Client> room = rooms.get(c.room);
                if (room != null) {
                    room.remove(c);
                    if (room.isEmpty()) rooms.remove(c.room, room);
                }
                if (c.ghost) broadcast(c, "L " + c.uuid);
            }
            try { s.close(); } catch (IOException ignored) { }
        }
    }

    static void broadcast(Client from, String line) {
        Set<Client> room = rooms.get(from.room);
        if (room == null) return;
        for (Client other : room) {
            if (other != from) other.send(line);
        }
    }

    /** Reads one line, giving up on lines longer than MAX_LINE (a hostile client cannot make us buffer more). */
    static String readLine(InputStream in) throws IOException {
        StringBuilder sb = new StringBuilder();
        for (int b; (b = in.read()) != -1; ) {
            if (b == '\n') return sb.toString().trim();
            if (sb.length() >= MAX_LINE) throw new IOException("line too long");
            sb.append((char) b);
        }
        return null;
    }
}
