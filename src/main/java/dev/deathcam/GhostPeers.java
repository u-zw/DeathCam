package dev.deathcam;

import com.mojang.authlib.GameProfile;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.item.ItemStack;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Queue;
import java.util.UUID;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

/**
 * Shows other DeathCam users' reanimated ghosts. A Minecraft server only carries its own packets, so ghost positions
 * travel through a small relay program (tools/relay/Relay.java) that you host, like cosmetic mods do with their own
 * backend. Everything here is visual: no hits, no items, nothing reaches the real world.
 *
 * Wire format, one text line per message. Client to relay: "HELLO room uuid name", "P x y z yaw pitch flags item",
 * "X" (my ghost is gone), "K" (keep-alive). Relay to client: "P uuid name x y z yaw pitch flags item", "L uuid".
 * flags: 1 = crouching, 2 = swimming, 4 = gliding.
 */
public final class GhostPeers {
    private static final int ID_BASE = -1_000_000; // client-only entity ids; the other ranges end at -900000
    private static final int MAX_PEERS = 32;
    private static final int TIMEOUT_TICKS = 100;  // a ghost that stopped updating for 5 seconds disappears
    private static final Pattern NAME = Pattern.compile("[A-Za-z0-9_]{1,16}");
    private static final Pattern ITEM = Pattern.compile("[a-z0-9_.:/-]{1,64}");

    private static final class Peer {
        RemotePlayer entity;
        UUID real;
        String name;
        int index, age;
        double tx, ty, tz;
        float tyaw, tpitch;
        int flags;
        String item = "-";
        String shownItem = "-";
    }

    private static final Map<UUID, Peer> peers = new HashMap<>();
    private static final Map<Object, UUID> realByEntity = new IdentityHashMap<>();
    private static final Queue<String> inbox = new ConcurrentLinkedQueue<>();
    private static volatile BlockingQueue<String> outbox;
    private static volatile Socket socket;
    private static String currentRelay = "", currentRoom = "";
    private static boolean sentGhost;
    private static int tickCount;
    private static boolean errorLogged;

    private GhostPeers() {}

    /** The real player behind a ghost entity (so the skin can be looked up), or null for any other entity. */
    public static UUID realUuid(Object entity) {
        return realByEntity.isEmpty() ? null : realByEntity.get(entity);
    }

    /**
     * Called every client tick. active = you are dead and in freecam or reanimated; ghost = your own ghost body while
     * reanimated (null otherwise). Connects only while all of that is true, a relay is set and you are on a server.
     */
    public static void tick(Minecraft mc, boolean active, RemotePlayer ghost) {
        try {
            tickInner(mc, active, ghost);
        } catch (RuntimeException e) { // a networking bug must never stop freecam
            if (!errorLogged) { errorLogged = true; System.err.println("[deathcam] ghost sharing failed: " + e); }
            shutdown(mc);
        }
    }

    private static void tickInner(Minecraft mc, boolean active, RemotePlayer ghost) {
        String relay = DeathCamConfig.relay == null ? "" : DeathCamConfig.relay.trim();
        String room = serverAddress(mc);
        if (!active || !DeathCamConfig.showOtherGhosts || relay.isEmpty() || room == null || mc.level == null || mc.player == null) {
            shutdown(mc);
            return;
        }
        if (outbox == null || !relay.equals(currentRelay) || !room.equals(currentRoom)) {
            shutdown(mc);
            start(relay, room, mc.player.getUUID(), mc.getUser().getName());
        }
        BlockingQueue<String> out = outbox;
        if (out != null) {
            if (ghost != null && ++tickCount % 2 == 0) {
                int flags = (ghost.isShiftKeyDown() ? 1 : 0) | (ghost.isSwimming() ? 2 : 0) | (ghost.getPose() == Pose.FALL_FLYING ? 4 : 0);
                String item = itemId(ghost.getMainHandItem());
                out.offer(String.format(Locale.ROOT, "P %.2f %.2f %.2f %.1f %.1f %d %s", ghost.getX(), ghost.getY(), ghost.getZ(),
                        ghost.getYRot(), ghost.getXRot(), flags, item));
                sentGhost = true;
            } else if (ghost == null && sentGhost) {
                out.offer("X");
                sentGhost = false;
            }
        }
        for (String line; (line = inbox.poll()) != null; ) receive(line);
        updateEntities(mc);
    }

    // ---- receiving -------------------------------------------------------------------------------------------

    private static void receive(String line) {
        String[] t = line.split(" ");
        try {
            if (t[0].equals("L") && t.length == 2) {
                Peer p = peers.get(UUID.fromString(t[1]));
                if (p != null) p.age = TIMEOUT_TICKS; // removed in updateEntities
            } else if (t[0].equals("P") && t.length == 10) {
                UUID id = UUID.fromString(t[1]);
                if (!NAME.matcher(t[2]).matches() || !ITEM.matcher(t[9]).matches() && !t[9].equals("-")) return;
                double x = Double.parseDouble(t[3]), y = Double.parseDouble(t[4]), z = Double.parseDouble(t[5]);
                float yaw = Float.parseFloat(t[6]), pitch = Float.parseFloat(t[7]);
                int flags = Integer.parseInt(t[8]);
                if (!Double.isFinite(x + y + z) || !Float.isFinite(yaw + pitch) || Math.abs(x) > 3.0E7 || Math.abs(z) > 3.0E7 || Math.abs(y) > 1.0E5) return;
                Peer p = peers.get(id);
                if (p == null) {
                    if (peers.size() >= MAX_PEERS) return;
                    p = new Peer();
                    p.real = id;
                    p.name = t[2];
                    p.tx = x; p.ty = y; p.tz = z; p.tyaw = yaw; p.tpitch = pitch;
                    for (int i = 0; i < MAX_PEERS; i++) {
                        final int idx = i;
                        if (peers.values().stream().noneMatch(q -> q.index == idx)) { p.index = idx; break; }
                    }
                    peers.put(id, p);
                }
                p.age = 0;
                p.tx = x; p.ty = y; p.tz = z; p.tyaw = yaw; p.tpitch = pitch;
                p.flags = flags & 7;
                p.item = t[9];
            }
        } catch (IllegalArgumentException ignored) { /* malformed line: skip it */ }
    }

    private static void updateEntities(Minecraft mc) {
        for (Peer p : new ArrayList<>(peers.values())) {
            if (++p.age > TIMEOUT_TICKS) { remove(mc, p); continue; }
            if (p.entity == null || mc.level.getEntity(ID_BASE - p.index) != p.entity) {
                if (p.entity != null) realByEntity.remove(p.entity);
                p.entity = spawn(mc, p);
            }
            RemotePlayer e = p.entity;
            e.xo = e.getX(); e.yo = e.getY(); e.zo = e.getZ();
            double dx = p.tx - e.getX(), dy = p.ty - e.getY(), dz = p.tz - e.getZ();
            if (dx * dx + dy * dy + dz * dz > 256.0) e.setPos(p.tx, p.ty, p.tz); // far away: snap
            else e.setPos(e.getX() + dx * 0.5, e.getY() + dy * 0.5, e.getZ() + dz * 0.5); // 10 updates a second: glide between them
            float yaw = e.getYRot() + Mth.wrapDegrees(p.tyaw - e.getYRot()) * 0.5F;
            float pitch = e.getXRot() + (p.tpitch - e.getXRot()) * 0.5F;
            e.yRotO = e.getYRot(); e.xRotO = e.getXRot();
            e.setYRot(yaw); e.setXRot(pitch);
            e.yHeadRotO = e.yHeadRot; e.yHeadRot = yaw;
            e.yBodyRotO = e.yBodyRot; e.yBodyRot = yaw;
            boolean crouch = (p.flags & 1) != 0, swim = (p.flags & 2) != 0, glide = (p.flags & 4) != 0;
            e.setShiftKeyDown(crouch);
            e.setSwimming(swim);
            Pose wanted = glide ? Pose.FALL_FLYING : swim ? Pose.SWIMMING : crouch ? Pose.CROUCHING : Pose.STANDING;
            if (e.getPose() != wanted) e.setPose(wanted);
            if (!p.item.equals(p.shownItem)) {
                e.setItemSlot(EquipmentSlot.MAINHAND, stackOf(p.item));
                p.shownItem = p.item;
            }
        }
    }

    private static RemotePlayer spawn(Minecraft mc, Peer p) {
        // A different UUID from the real player: the level refuses a second entity with the same one. The skin is
        // looked up with the real UUID by AbstractClientPlayerMixin.
        RemotePlayer e = new RemotePlayer(mc.level, new GameProfile(UUID.randomUUID(), p.name));
        DeathCam.showAllSkinLayers(e);
        e.setId(ID_BASE - p.index);
        e.setPos(p.tx, p.ty, p.tz);
        e.setYRot(p.tyaw);
        e.setXRot(p.tpitch);
        e.xo = p.tx; e.yo = p.ty; e.zo = p.tz;
        e.yRotO = p.tyaw; e.xRotO = p.tpitch;
        e.yHeadRot = e.yHeadRotO = p.tyaw;
        e.yBodyRot = e.yBodyRotO = p.tyaw;
        e.setNoGravity(true);
        e.setGlowingTag(true);
        mc.level.addEntity(e);
        realByEntity.put(e, p.real);
        p.shownItem = "-";
        return e;
    }

    private static void remove(Minecraft mc, Peer p) {
        if (p.entity != null) {
            realByEntity.remove(p.entity);
            if (mc.level != null) mc.level.removeEntity(ID_BASE - p.index, Entity.RemovalReason.DISCARDED);
        }
        peers.remove(p.real);
    }

    private static String itemId(ItemStack st) {
        if (st == null || st.isEmpty()) return "-";
        String id = BuiltInRegistries.ITEM.getKey(st.getItem()).toString();
        return ITEM.matcher(id).matches() ? id : "-";
    }

    private static ItemStack stackOf(String id) {
        if (id.equals("-")) return ItemStack.EMPTY;
        int colon = id.indexOf(':');
        String ns = colon < 0 ? "minecraft" : id.substring(0, colon), path = colon < 0 ? id : id.substring(colon + 1);
        try {
            return BuiltInRegistries.ITEM.getOptional(Identifier.fromNamespaceAndPath(ns, path)).map(ItemStack::new).orElse(ItemStack.EMPTY);
        } catch (RuntimeException e) {
            return ItemStack.EMPTY;
        }
    }

    /** The server address the way you typed it (lower case, without the default port): ghosts are shared per server. */
    private static String serverAddress(Minecraft mc) {
        Object sd = mc.getCurrentServer();
        if (sd == null) return null; // singleplayer
        Object v = null;
        try { v = sd.getClass().getField("ip").get(sd); }
        catch (ReflectiveOperationException e) {
            try { v = sd.getClass().getMethod("ip").invoke(sd); } catch (ReflectiveOperationException ignored) { return null; }
        }
        if (v == null) return null;
        String s = v.toString().trim().toLowerCase(Locale.ROOT);
        if (s.endsWith(":25565")) s = s.substring(0, s.length() - 6);
        return s.isEmpty() || s.length() > 100 || s.contains(" ") ? null : s;
    }

    // ---- connection ------------------------------------------------------------------------------------------

    private static void start(String relay, String room, UUID me, String name) {
        int colon = relay.lastIndexOf(':');
        final String host = colon < 0 ? relay : relay.substring(0, colon);
        int parsed = 25599;
        try { if (colon >= 0) parsed = Integer.parseInt(relay.substring(colon + 1).trim()); } catch (NumberFormatException ignored) { }
        final int port = parsed;
        final BlockingQueue<String> out = new LinkedBlockingQueue<>(256);
        outbox = out;
        currentRelay = relay;
        currentRoom = room;
        sentGhost = false;
        Thread t = new Thread(() -> connectLoop(host, port, room, me, name, out), "deathcam-relay");
        t.setDaemon(true);
        t.start();
    }

    private static void connectLoop(String host, int port, String room, UUID me, String name, BlockingQueue<String> out) {
        long backoff = 1000;
        while (outbox == out) {
            try (Socket s = new Socket()) {
                s.connect(new InetSocketAddress(host, port), 5000);
                s.setTcpNoDelay(true);
                socket = s;
                BufferedWriter w = new BufferedWriter(new OutputStreamWriter(s.getOutputStream(), StandardCharsets.UTF_8));
                BufferedReader r = new BufferedReader(new InputStreamReader(s.getInputStream(), StandardCharsets.UTF_8));
                w.write("HELLO " + room + " " + me + " " + name + "\n");
                w.flush();
                Thread reader = new Thread(() -> {
                    try {
                        for (String line; (line = r.readLine()) != null; ) {
                            if (line.length() < 300 && inbox.size() < 2000) inbox.add(line);
                        }
                    } catch (IOException ignored) { /* the writer loop notices the closed socket */ }
                    try { s.close(); } catch (IOException ignored) { }
                }, "deathcam-relay-reader");
                reader.setDaemon(true);
                reader.start();
                backoff = 1000;
                while (outbox == out && !s.isClosed()) {
                    String m = out.poll(20, TimeUnit.SECONDS);
                    w.write(m == null ? "K" : m);
                    w.write('\n');
                    w.flush();
                }
            } catch (IOException | RuntimeException e) {
                // relay unreachable or dropped: try again below
            } catch (InterruptedException e) {
                return;
            }
            try { Thread.sleep(backoff); } catch (InterruptedException e) { return; }
            backoff = Math.min(15_000, backoff * 2);
        }
    }

    /** Disconnects and removes every shown ghost. Safe to call at any time. */
    public static void shutdown(Minecraft mc) {
        if (outbox != null) {
            BlockingQueue<String> out = outbox;
            if (sentGhost) out.offer("X");
            outbox = null;
            Socket s = socket;
            socket = null;
            if (s != null) { try { s.close(); } catch (IOException ignored) { } }
        }
        sentGhost = false;
        currentRelay = "";
        currentRoom = "";
        inbox.clear();
        for (Peer p : new ArrayList<>(peers.values())) remove(mc, p);
        peers.clear();
        realByEntity.clear();
    }
}
