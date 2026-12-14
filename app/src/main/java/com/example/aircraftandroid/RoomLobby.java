package com.example.aircraftandroid;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.InputFilter;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import java.io.IOException;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.IntConsumer;
import edu.hitsz.net.GameClient;
import edu.hitsz.net.Message;
import edu.hitsz.net.RoomServer;
import static com.example.aircraftandroid.ArcadeSettings.*;
import static edu.hitsz.net.Message.Type.*;

/** Main-thread owner of a LAN session. A new lobby is used after leaving a room. */
final class RoomLobby implements AutoCloseable {
    private final MainActivity ui;
    private final SharedPreferences prefs;
    private RoomServer server;
    private RoomDiscovery discovery;
    private GameClient client;
    private boolean closed, advertised;
    private int code;
    private String endpoints;
    private TextView countdown;

    RoomLobby(MainActivity ui) {
        this.ui = ui;
        prefs = ui.getPreferences(Context.MODE_PRIVATE);
    }

    private EditText input(LinearLayout panel, String hint, boolean numeric) {
        EditText field = new EditText(ui);
        field.setHint(hint);
        field.setContentDescription(hint);
        field.setInputType(numeric ? InputType.TYPE_CLASS_NUMBER : InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        field.setSingleLine();
        field.setGravity(Gravity.CENTER);
        field.setTextSize(numeric ? 21 : 15);
        field.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        field.setTextColor(IVORY);
        field.setHintTextColor(0xFFA4B6DE);
        field.setSelectAllOnFocus(true);
        GradientDrawable border = new GradientDrawable();
        border.setColor(0xFF101B3B);
        border.setStroke(ui.dp(2), 0xFF496398);
        field.setBackground(border);
        LinearLayout.LayoutParams layout = new LinearLayout.LayoutParams(-1, ui.dp(48));
        layout.topMargin = ui.dp(8);
        panel.addView(field, layout);
        return field;
    }

    private void show(LinearLayout panel) {
        ui.dismissDialog();
        ui.showResult(panel);
    }

    void open() {
        LinearLayout panel = ui.settingsPanel("联机大厅");
        ui.addResultNote(panel, "玩家 ID");
        EditText id = input(panel, "数字玩家 ID", true);
        String saved = prefs.getString("player_id", "");
        id.setText(saved.isEmpty() ? String.valueOf(ThreadLocalRandom.current().nextInt(10000, 100000)) : saved);
        ui.addAction(panel, "创建房间", GOLD, v -> withId(id, this::create));
        ui.addAction(panel, "加入房间", IVORY, v -> withId(id, player -> joinForm(player, 0)));
        ui.addResultNote(panel, "同一 Wi-Fi 或手机热点");
        ui.addAction(panel, "快速匹配", IVORY, v -> withId(id, player -> cloud(player, false)));
        ui.addAction(panel, "云排行榜", IVORY, v -> cloud(0, true));
        ui.addAction(panel, "返回菜单", IVORY, v -> ui.showMenu());
        show(panel);
    }

    private void withId(EditText field, IntConsumer next) {
        int player;
        try {
            player = Integer.parseInt(field.getText().toString().trim());
            if (player < 0) throw new NumberFormatException();
        } catch (NumberFormatException e) {
            field.setError("请输入 0 至 2147483647 的数字 ID");
            return;
        }
        prefs.edit().putString("player_id", Integer.toString(player)).apply();
        next.accept(player);
    }

    private void cloud(int player, boolean ranking) {
        LinearLayout panel = ui.settingsPanel(ranking ? "云排行榜" : "快速匹配");
        ui.addResultNote(panel, "独立服务器 · TCP " + Message.PORT);
        EditText host = input(panel, "服务器 IP 或主机名", false);
        host.setText(prefs.getString("host", "10.0.2.2"));
        if (!ranking) ui.addResultNote(panel, "普通难度 · 180 秒 · 阵亡后锁分");
        ui.addAction(panel, ranking ? "查看排名" : "开始匹配", GOLD, v -> {
            String address = host.getText().toString().trim();
            if (address.isEmpty()) { host.setError("请输入服务器地址"); return; }
            prefs.edit().putString("host", address).apply();
            ui.connectCloud(address, player, ranking);
        });
        ui.addAction(panel, "返回大厅", IVORY, v -> open());
        show(panel);
    }

    private void waiting(String title, String message) {
        LinearLayout panel = ui.settingsPanel(title);
        ui.addResultNote(panel, message);
        ui.addAction(panel, "取消", IVORY, v -> ui.returnToLobby());
        show(panel);
    }

    private void create(int player) {
        waiting("创建房间", "正在启动房间服务…");
        new Thread(() -> {
            try {
                RoomServer created = new RoomServer();
                String addresses = RoomDiscovery.addresses(created.port());
                ui.runOnUiThread(() -> {
                    if (closed) { created.close(); return; }
                    server = created;
                    code = created.code();
                    endpoints = addresses;
                    connect("127.0.0.1", created.port(), created.hostRequest(player));
                });
            } catch (IOException | SecurityException e) {
                ui.runOnUiThread(() -> { if (!closed) error("无法开房，请检查本地网络权限"); });
            }
        }, "RoomSetup").start();
    }

    private void joinForm(int player, int previous) {
        LinearLayout panel = ui.settingsPanel("加入房间");
        ui.addResultNote(panel, "输入房主显示的四位房间号");
        EditText number = input(panel, "房间号", true);
        number.setFilters(new InputFilter[]{new InputFilter.LengthFilter(4)});
        if (previous != 0) number.setText(String.valueOf(previous));
        EditText address = input(panel, "直连地址（选填）", false);
        ui.addResultNote(panel, "自动搜索失败时填写房主的 IP:端口");
        ui.addAction(panel, "确认加入", GOLD, v -> {
            String digits = number.getText().toString();
            if (!digits.matches("[1-9][0-9]{3}")) { number.setError("请输入四位房间号"); return; }
            code = Integer.parseInt(digits);
            String direct = address.getText().toString().trim();
            Message request = new Message(JOIN_ROOM, player, code);
            if (!direct.isEmpty()) {
                int split = direct.lastIndexOf(':');
                try {
                    int port = Integer.parseInt(direct.substring(split + 1));
                    if (split <= 0 || port < 1 || port > 65535) throw new NumberFormatException();
                    waiting("正在连接", "房间 " + code);
                    connect(direct.substring(0, split), port, request);
                } catch (NumberFormatException e) { address.setError("格式示例 192.168.1.8:32000"); }
                return;
            }
            waiting("搜索房间", "正在局域网中寻找 " + code + "…");
            discovery = new RoomDiscovery(ui);
            discovery.find(code, (host, port) -> {
                waiting("正在连接", "房间 " + code);
                connect(host, port, request);
            }, () -> {
                Toast.makeText(ui, "未找到房间，请检查网络或使用直连地址", Toast.LENGTH_LONG).show();
                joinForm(player, code);
            });
        });
        ui.addAction(panel, "返回大厅", IVORY, v -> open());
        show(panel);
    }

    private void connect(String host, int port, Message request) {
        client = new GameClient(event -> ui.runOnUiThread(() -> {
            if (!closed) handle(event);
        }));
        ui.useRoomClient(client);
        client.start(host, port, request);
    }

    private void handle(Message event) {
        switch (event.type) {
            case ROOM_INFO:
                if (event.get(3) < 0 || event.get(3) > 2) { error("房间难度无效"); return; }
                if (server != null && !advertised) {
                    advertised = true;
                    discovery = new RoomDiscovery(ui);
                    discovery.advertise(code, server.port(), text -> Toast.makeText(ui, text, Toast.LENGTH_LONG).show());
                }
                room(event);
                break;
            case COUNTDOWN:
                if (countdown == null) {
                    LinearLayout panel = ui.settingsPanel("即将开始");
                    countdown = ui.addResultNote(panel, "");
                    countdown.setTextColor(GOLD);
                    countdown.setTextSize(54);
                    show(panel);
                }
                countdown.setText(String.format(java.util.Locale.ROOT, "%d", event.get(0)));
                break;
            case ROOM_START:
                if (event.get(2) < 0 || event.get(2) > 2) { error("房间难度无效"); return; }
                countdown = null;
                ui.startRoomRound(event);
                break;
            case RESULT:
                ui.stopRoomRound();
                int mine = event.get(0), theirs = event.get(1);
                LinearLayout panel = ui.resultPanel(mine == theirs ? "平局" : mine > theirs ? "胜利" : "惜败", mine);
                ui.addResultNote(panel, "对手 " + theirs + " 分 · 局域网对战");
                ui.addAction(panel, "再来一局", GOLD, v -> {
                    client.command(new Message(REMATCH));
                    waiting("再来一局", "等待对手同意…");
                });
                ui.addAction(panel, "退出房间", IVORY, v -> ui.returnToLobby());
                show(panel);
                break;
            case SCORE: case CLOCK: case FINISH: ui.handleNetwork(event); break;
            case ROOM_FULL: error("房间已满或对战已经开始"); break;
            case DUPLICATE: error("玩家 ID 与房主重复，请更换 ID"); break;
            case WRONG_ROOM: error("房间号不匹配，请核对房间号"); break;
            case LEFT: error("对手已离开房间"); break;
            default: error("连接中断或房间已关闭，请检查网络");
        }
    }

    private void room(Message state) {
        int owner = state.get(0), guest = state.get(1), level = state.get(3), seconds = state.get(4);
        boolean ready = state.get(2) == 1;
        LinearLayout panel = ui.settingsPanel("对战房间");
        TextView number = ui.addResultNote(panel, Integer.toString(code));
        number.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        number.setTextSize(36);
        number.setLetterSpacing(.16f);
        number.setTextColor(GOLD);
        if (server != null) ui.addResultNote(panel, "直连地址  " + endpoints).setTextIsSelectable(true);
        ui.addResultNote(panel, "房主  " + owner + "\n好友  " + (guest < 0 ? "等待加入" : guest + (ready ? "  已准备" : "  未准备")));
        String[] levels = {"简单", "普通", "困难"};
        boolean survival = seconds == Message.SURVIVAL;
        if (survival) ui.addResultNote(panel, "不限时 · 双方阵亡后按得分决胜");
        if (server != null) {
            ui.addResultNote(panel, "点击切换难度和时长");
            option(panel, "难度", levels[level], v -> client.command(new Message(CONFIG, (level + 1) % 3, seconds)));
            int next = seconds == 180 ? Message.SURVIVAL : seconds + 60;
            option(panel, "时长", survival ? "生存赛" : seconds + "s",
                    v -> client.command(new Message(CONFIG, level, next)));
            ui.addAction(panel, "开始游戏", ready ? GOLD : 0xFF8994AD, v -> {
                if (ready) client.command(new Message(BEGIN));
                else Toast.makeText(ui, "请等待好友加入并准备", Toast.LENGTH_SHORT).show();
            });
        } else {
            ui.addResultNote(panel, levels[level] + "难度 · " + (survival ? "生存赛" : seconds + " 秒"));
            ui.addAction(panel, ready ? "取消准备" : "准备", GOLD,
                    v -> client.command(new Message(READY, ready ? 0 : 1)));
        }
        ui.addAction(panel, server != null ? "解散房间" : "退出房间", IVORY, v -> ui.returnToLobby());
        show(panel);
    }

    private void option(LinearLayout panel, String name, String value, View.OnClickListener click) {
        ArcadeSettings.Label label = new ArcadeSettings.Label(ui, name, IVORY);
        label.setValue(value);
        label.setFocusable(true);
        label.setOnClickListener(click);
        panel.addView(label, new LinearLayout.LayoutParams(-1, ui.dp(48)));
    }

    private void error(String message) {
        ui.stopRoomRound();
        close();
        LinearLayout panel = ui.settingsPanel("联机提示");
        ui.addResultNote(panel, message);
        ui.addAction(panel, "返回大厅", GOLD, v -> ui.returnToLobby());
        show(panel);
    }

    @Override public void close() {
        if (closed) return;
        closed = true;
        if (discovery != null) discovery.close();
        if (client != null) client.close();
        if (server != null) server.close();
    }
}
