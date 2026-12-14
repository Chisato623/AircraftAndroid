package com.example.aircraftandroid;

import android.content.Context;
import android.net.nsd.NsdManager;
import android.net.nsd.NsdServiceInfo;
import android.os.Handler;
import android.os.Looper;
import java.net.*;
import java.util.Collections;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/** NSD advertises the TCP endpoint only. The room code is checked again on connection. */
@SuppressWarnings("deprecation")
final class RoomDiscovery implements AutoCloseable {
    private static final String TYPE = "_aircraft._tcp.";
    private final NsdManager nsd;
    private final Handler main = new Handler(Looper.getMainLooper());
    private NsdManager.RegistrationListener registration;
    private NsdManager.DiscoveryListener search;
    private boolean closed, resolving;

    RoomDiscovery(Context context) {
        nsd = context.getSystemService(NsdManager.class);
    }

    static String addresses(int port) {
        StringBuilder endpoints = new StringBuilder();
        try {
            for (NetworkInterface network : Collections.list(NetworkInterface.getNetworkInterfaces())) {
                for (InetAddress address : Collections.list(network.getInetAddresses())) {
                    if (address instanceof Inet4Address && address.isSiteLocalAddress()) {
                        if (endpoints.length() > 0) endpoints.append("\n");
                        endpoints.append(address.getHostAddress()).append(':').append(port);
                    }
                }
            }
        } catch (SocketException | SecurityException ignored) { }
        return endpoints.length() == 0 ? "TCP 端口 " + port : endpoints.toString();
    }

    void advertise(int code, int port, Consumer<String> warning) {
        String name = "Aircraft-" + code;
        NsdServiceInfo service = new NsdServiceInfo();
        service.setServiceName(name);
        service.setServiceType(TYPE);
        service.setPort(port);
        registration = new NsdManager.RegistrationListener() {
            @Override public void onServiceRegistered(NsdServiceInfo info) {
                if (!name.equals(info.getServiceName())) warn("房间号冲突，请重新开房或使用直连地址");
            }
            @Override public void onRegistrationFailed(NsdServiceInfo info, int error) {
                warn("自动发现不可用，请使用直连地址");
            }
            private void warn(String text) { main.post(() -> { if (!closed) warning.accept(text); }); }
            @Override public void onServiceUnregistered(NsdServiceInfo info) { }
            @Override public void onUnregistrationFailed(NsdServiceInfo info, int error) { }
        };
        try { nsd.registerService(service, NsdManager.PROTOCOL_DNS_SD, registration); }
        catch (RuntimeException e) { warning.accept("自动发现不可用，请使用直连地址"); }
    }

    void find(int code, BiConsumer<String, Integer> found, Runnable failed) {
        String name = "Aircraft-" + code;
        Runnable fail = () -> {
            if (!closed) {
                close();
                failed.run();
            }
        };
        main.postDelayed(fail, 9000);
        search = new NsdManager.DiscoveryListener() {
            @Override public void onServiceFound(NsdServiceInfo service) {
                if (!name.equalsIgnoreCase(service.getServiceName())) return;
                main.post(() -> {
                    if (closed || resolving) return;
                    resolving = true;
                    try {
                        nsd.resolveService(service, new NsdManager.ResolveListener() {
                            @Override public void onResolveFailed(NsdServiceInfo info, int error) { main.post(fail); }
                            @Override public void onServiceResolved(NsdServiceInfo info) {
                                main.post(() -> {
                                    if (closed) return;
                                    if (info.getHost() == null || info.getPort() <= 0) { fail.run(); return; }
                                    close();
                                    found.accept(info.getHost().getHostAddress(), info.getPort());
                                });
                            }
                        });
                    } catch (RuntimeException e) { fail.run(); }
                });
            }
            @Override public void onStartDiscoveryFailed(String type, int error) { main.post(fail); }
            @Override public void onStopDiscoveryFailed(String type, int error) { }
            @Override public void onDiscoveryStarted(String type) { }
            @Override public void onDiscoveryStopped(String type) { }
            @Override public void onServiceLost(NsdServiceInfo info) { }
        };
        try { nsd.discoverServices(TYPE, NsdManager.PROTOCOL_DNS_SD, search); }
        catch (RuntimeException e) { fail.run(); }
    }

    @Override public void close() {
        if (closed) return;
        closed = true;
        main.removeCallbacksAndMessages(null);
        try {
            if (registration != null) nsd.unregisterService(registration);
            if (search != null) nsd.stopServiceDiscovery(search);
        } catch (IllegalArgumentException | IllegalStateException | SecurityException ignored) { }
    }
}
