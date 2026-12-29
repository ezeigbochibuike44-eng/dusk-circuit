package com.chibuike.duskcircuit;

import java.io.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.*;

/** Two-player link over the local network: TCP for the race, UDP broadcast to find the host. */
final class Link {
    interface Listener { void on(String type, String data); }

    private static final int PORT = 47800, FIND_PORT = 47801;
    private static final String ASK = "DUSK?", ANSWER = "DUSK!";
    private final Listener listener;
    private final ExecutorService sender = Executors.newSingleThreadExecutor();
    private volatile int session;
    private ServerSocket server;
    private Socket socket;
    private DatagramSocket beacon;
    private PrintWriter out;

    Link(Listener listener) { this.listener = listener; }

    void host() {
        final int id = restart();
        new Thread(() -> {
            try {
                ServerSocket s = new ServerSocket();
                s.setReuseAddress(true);
                s.bind(new InetSocketAddress(PORT));
                synchronized (this) { if (id != session) { s.close(); return; } server = s; }
                answerSearches(id);
                emit(id, "hosting", String.join(" or ", addresses()));
                Socket peer = s.accept();
                s.close();
                run(id, peer);
            } catch (IOException e) { emit(id, "error", "Could not host. Close other copies of the game and try again."); }
        }).start();
    }

    void join(String ip) {
        final int id = restart();
        new Thread(() -> {
            try {
                Socket peer = new Socket();
                peer.connect(new InetSocketAddress(ip, PORT), 5000);
                run(id, peer);
            } catch (IOException e) { emit(id, "error", "No host found at " + ip + ". Check both phones are on the same network."); }
        }).start();
    }

    void find() {
        final int id = restart();
        new Thread(() -> {
            try (DatagramSocket s = new DatagramSocket()) {
                s.setBroadcast(true);
                s.setSoTimeout(1000);
                byte[] ask = ASK.getBytes("UTF-8");
                for (int attempt = 0; attempt < 4 && id == session; attempt++) {
                    for (InetAddress target : broadcasts()) {
                        try { s.send(new DatagramPacket(ask, ask.length, target, FIND_PORT)); } catch (IOException ignored) { }
                    }
                    try {
                        DatagramPacket reply = new DatagramPacket(new byte[16], 16);
                        s.receive(reply);
                        if (ANSWER.equals(new String(reply.getData(), 0, reply.getLength(), "UTF-8"))) {
                            emit(id, "found", reply.getAddress().getHostAddress());
                            return;
                        }
                    } catch (SocketTimeoutException ignored) { }
                }
                emit(id, "error", "No host found. Type the host IP instead.");
            } catch (IOException e) { emit(id, "error", "Search failed. Type the host IP instead."); }
        }).start();
    }

    private void answerSearches(int id) {
        new Thread(() -> {
            try {
                DatagramSocket s = new DatagramSocket(FIND_PORT);
                synchronized (this) { if (id != session) { s.close(); return; } beacon = s; }
                byte[] answer = ANSWER.getBytes("UTF-8");
                while (id == session) {
                    DatagramPacket p = new DatagramPacket(new byte[16], 16);
                    s.receive(p);
                    if (ASK.equals(new String(p.getData(), 0, p.getLength(), "UTF-8")))
                        s.send(new DatagramPacket(answer, answer.length, p.getAddress(), p.getPort()));
                }
            } catch (IOException ignored) { }
        }).start();
    }

    private void run(int id, Socket peer) throws IOException {
        peer.setTcpNoDelay(true);
        peer.setSoTimeout(15000);
        synchronized (this) {
            if (id != session) { peer.close(); return; }
            socket = peer;
            out = new PrintWriter(new BufferedWriter(new OutputStreamWriter(peer.getOutputStream(), "UTF-8")), true);
            if (beacon != null) beacon.close();
        }
        emit(id, "connected", "");
        heartbeat(id);
        try (BufferedReader in = new BufferedReader(new InputStreamReader(peer.getInputStream(), "UTF-8"))) {
            for (String line; (line = in.readLine()) != null; ) if (!line.isEmpty()) emit(id, "msg", line);
        } catch (IOException ignored) { }
        emit(id, "closed", "The other player left.");
    }

    private void heartbeat(int id) {
        new Thread(() -> {
            while (id == session) {
                send("");
                try { Thread.sleep(3000); } catch (InterruptedException e) { return; }
            }
        }).start();
    }

    void send(String line) {
        if (sender.isShutdown()) return;
        sender.execute(() -> {
            PrintWriter w;
            synchronized (this) { w = out; }
            if (w != null) w.println(line);
        });
    }

    synchronized void close() { restart(); }

    private synchronized int restart() {
        session++;
        try { if (server != null) server.close(); } catch (IOException ignored) { }
        try { if (socket != null) socket.close(); } catch (IOException ignored) { }
        if (beacon != null) beacon.close();
        server = null; socket = null; beacon = null; out = null;
        return session;
    }

    private void emit(int id, String type, String data) { if (id == session) listener.on(type, data); }

    private static List<NetworkInterface> interfaces() {
        List<NetworkInterface> list = new ArrayList<>();
        try {
            for (NetworkInterface n : Collections.list(NetworkInterface.getNetworkInterfaces())) {
                // skip mobile data and VPN interfaces
                if (n.isUp() && !n.isLoopback() && !n.getName().matches("(rmnet|ccmni|pdp|tun|ppp|dummy).*")) list.add(n);
            }
        } catch (SocketException ignored) { }
        return list;
    }

    static List<String> addresses() {
        List<String> found = new ArrayList<>();
        for (NetworkInterface n : interfaces())
            for (InetAddress a : Collections.list(n.getInetAddresses()))
                if (a instanceof Inet4Address && a.isSiteLocalAddress()) found.add(a.getHostAddress());
        return found;
    }

    private static List<InetAddress> broadcasts() {
        List<InetAddress> list = new ArrayList<>();
        for (NetworkInterface n : interfaces())
            for (InterfaceAddress a : n.getInterfaceAddresses())
                if (a.getBroadcast() != null) list.add(a.getBroadcast());
        return list;
    }
}
