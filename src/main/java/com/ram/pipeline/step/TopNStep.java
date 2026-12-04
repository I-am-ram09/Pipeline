package com.ram.pipeline.step;

import com.ram.pipeline.model.DataRecord;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.PriorityQueue;

/**
 * Keeps the N records with the largest value in a numeric field, largest first.
 * Uses a min-heap of size N, so it runs in O(n log N) time and O(N) space, which is
 * better than sorting everything when N is much smaller than n.
 * Ties keep the record that appeared first.
 */
public final class TopNStep implements Step {
    private final String field;
    private final int n;

    public TopNStep(String field, int n) {
        if (n <= 0) {
            throw new IllegalArgumentException("n must be positive");
        }
        this.field = field;
        this.n = n;
    }

    private record Entry(double value, int index, DataRecord record) {}

    @Override
    public String name() {
        return "top " + n + " by " + field;
    }

    @Override
    public List<DataRecord> apply(List<DataRecord> input) {
        // The heap's head is the weakest entry kept so far: lowest value, and among equal
        // values the latest one, so that earlier records win ties.
        Comparator<Entry> weakestFirst = Comparator.<Entry>comparingDouble(Entry::value)
                .thenComparing(Comparator.comparingInt(Entry::index).reversed());
        PriorityQueue<Entry> heap = new PriorityQueue<>(weakestFirst);
        int index = 0;
        for (DataRecord record : input) {
            heap.offer(new Entry(record.number(field), index++, record));
            if (heap.size() > n) {
                heap.poll();
            }
        }
        List<Entry> kept = new ArrayList<>(heap);
        kept.sort(weakestFirst.reversed());
        return kept.stream().map(Entry::record).toList();
    }
}
