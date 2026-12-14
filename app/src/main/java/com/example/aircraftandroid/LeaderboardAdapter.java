package com.example.aircraftandroid;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.appcompat.widget.AppCompatTextView;
import androidx.core.widget.TextViewCompat;

import java.util.Collections;
import java.util.List;

/** Binds score records to reusable ListView rows. */
final class LeaderboardAdapter extends BaseAdapter {
    private List<ScoreRecord> records = Collections.emptyList();

    void setRecords(List<ScoreRecord> records) {
        this.records = records;
        notifyDataSetChanged();
    }

    @Override public int getCount() { return records.size(); }
    @Override public ScoreRecord getItem(int position) { return records.get(position); }
    @Override public long getItemId(int position) { return getItem(position).playerId; }
    @Override public boolean hasStableIds() { return true; }

    @Override public View getView(int position, View recycled, ViewGroup parent) {
        Row row = recycled instanceof Row ? (Row) recycled : new Row(parent.getContext());
        row.bind(position, getItem(position));
        return row;
    }

    static Row header(Context context) {
        Row row = new Row(context);
        row.rank.setText("排名");
        row.player.setText("玩家 ID");
        row.points.setText("得分");
        row.setBackgroundColor(0xFF192850);
        return row;
    }

    static final class Row extends LinearLayout {
        private static final int[] PODIUM = {0xFFFFD629, 0xFFD3E5FF, 0xFFFF985D};
        private final TextView rank, player, points;
        private final Paint ink = new Paint();
        private int medal;

        Row(Context context) {
            super(context);
            setWillNotDraw(false);
            setGravity(Gravity.CENTER_VERTICAL);
            setPadding(dp(6), 0, dp(12), 0);
            setMinimumHeight(dp(52));
            rank = column(Gravity.CENTER, dp(56), 0);
            player = column(Gravity.START, 0, 1);
            points = column(Gravity.END, 0, 1);
        }

        private int dp(int value) { return Math.round(value * getResources().getDisplayMetrics().density); }

        private TextView column(int gravity, int width, int weight) {
            TextView cell = new AppCompatTextView(getContext());
            cell.setGravity(gravity | Gravity.CENTER_VERTICAL);
            cell.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
            cell.setTextColor(0xFFB9D3FF);
            cell.setTextSize(15);
            cell.setSingleLine();
            cell.setHorizontallyScrolling(false);
            cell.setPadding(dp(4), 0, dp(4), 0);
            addView(cell, new LayoutParams(width, -1, weight));
            return cell;
        }

        void bind(int index, ScoreRecord record) {
            medal = index < PODIUM.length ? PODIUM[index] : 0;
            setBackgroundColor(index % 2 == 0 ? 0xF5101939 : 0xF508102A);
            rank.setTextColor(medal == 0 ? 0xFF9AB3E4 : 0xFF111734);
            rank.setText(String.valueOf(index + 1));
            rank.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 17);
            player.setTextColor(ArcadeSettings.IVORY);
            player.setText(String.valueOf(record.playerId));
            points.setTextColor(medal == 0 ? 0xFF7FE7FF : medal);
            points.setText(String.format(java.util.Locale.ROOT, "%06d", record.score));
            TextViewCompat.setAutoSizeTextTypeUniformWithConfiguration(player, 10, 17, 1, TypedValue.COMPLEX_UNIT_SP);
            TextViewCompat.setAutoSizeTextTypeUniformWithConfiguration(points, 10, 21, 1, TypedValue.COMPLEX_UNIT_SP);
            setContentDescription("第" + (index + 1) + "名，玩家" + record.playerId + "，" + record.score + "分");
            invalidate();
        }

        @Override protected void onDraw(Canvas c) {
            if (isPressed() || isFocused()) c.drawColor(0x663859A5);
            if (medal == 0) return;
            ink.setColor(medal);
            c.drawRect(0, 0, dp(3), getHeight(), ink);
            int save = c.save();
            c.translate(rank.getLeft() + rank.getWidth() / 2f, getHeight() / 2f);
            c.scale(dp(2), dp(2));
            ink.setColor(0xFFB53151);
            c.drawRect(-5, 4, -1, 10, ink);
            c.drawRect(1, 4, 5, 10, ink);
            ink.setColor(medal);
            c.drawRect(-7, -4, 7, 4, ink);
            c.drawRect(-6, -6, 6, 6, ink);
            c.drawRect(-4, -7, 4, 7, ink);
            ink.setColor(0xAAFFFFFF);
            c.drawRect(-4, -7, 4, -6, ink);
            ink.setColor(0x55000000);
            c.drawRect(-4, 6, 4, 7, ink);
            c.restoreToCount(save);
        }
    }
}
