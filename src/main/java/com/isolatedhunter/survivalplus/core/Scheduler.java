package com.isolatedhunter.survivalplus.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Runs tasks a number of server ticks later (on the server thread). */
public final class Scheduler {

    private final TreeMap<Long, List<Runnable>> tasks = new TreeMap<>();
    private long tick;

    public void later(int ticks, Runnable task) {
        tasks.computeIfAbsent(tick + Math.max(1, ticks), t -> new ArrayList<>()).add(task);
    }

    public void tick() {
        tick++;
        while (!tasks.isEmpty() && tasks.firstKey() <= tick) {
            Map.Entry<Long, List<Runnable>> due = tasks.pollFirstEntry();
            for (Runnable task : due.getValue()) {
                try {
                    task.run();
                } catch (RuntimeException e) {
                    com.isolatedhunter.survivalplus.SurvivalPlus.LOGGER.error("Scheduled task failed", e);
                }
            }
        }
    }

    public void clear() {
        tasks.clear();
    }
}
