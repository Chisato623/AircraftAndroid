package com.example.aircraftandroid;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.TextView;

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
        View row = recycled;
        if (row == null) {
            row = LayoutInflater.from(parent.getContext()).inflate(android.R.layout.simple_list_item_2, parent, false);
        }
        ScoreRecord record = getItem(position);
        TextView name = row.findViewById(android.R.id.text1);
        TextView score = row.findViewById(android.R.id.text2);
        name.setText((position + 1) + ". 玩家 " + record.playerId);
        score.setText(record.score + " 分");
        return row;
    }
}
