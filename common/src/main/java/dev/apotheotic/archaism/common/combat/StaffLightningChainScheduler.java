package dev.apotheotic.archaism.common.combat;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Owner-scoped delayed trail and hit queue for lightning spell chains. */
public final class StaffLightningChainScheduler {
    private static final int MAX_PENDING_TASKS_PER_CASTER = 2048;
    private static final long TASK_EXPIRY_TICKS = 40L;
    private static final Map<UUID, List<Task>> PENDING = new HashMap<>();

    private StaffLightningChainScheduler() {}

    public static synchronized void scheduleSegment(
            UUID casterId, long currentTick, String dimensionId, UUID targetId,
            double originX, double originY, double originZ,
            double targetX, double targetY, double targetZ,
            double damage, double range, double pitch, List<UUID> visited
    ) {
        if (casterId == null || dimensionId == null || dimensionId.isBlank() || targetId == null
                || !Double.isFinite(originX) || !Double.isFinite(originY) || !Double.isFinite(originZ)
                || !Double.isFinite(targetX) || !Double.isFinite(targetY) || !Double.isFinite(targetZ)
                || !Double.isFinite(damage) || damage <= 0.0D
                || !Double.isFinite(range) || range < 1.0D
                || !Double.isFinite(pitch) || pitch <= 0.0D) return;

        double dx = targetX - originX;
        double dy = targetY - originY;
        double dz = targetZ - originZ;
        double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (!Double.isFinite(distance) || distance <= 1.0E-6D) return;

        List<UUID> safeVisited = visited == null ? List.of() : List.copyOf(visited);
        long expiryTick = currentTick + TASK_EXPIRY_TICKS;
        List<Task> tasks = PENDING.computeIfAbsent(casterId, ignored -> new ArrayList<>());

        for (int index = 1; index < distance && tasks.size() < MAX_PENDING_TASKS_PER_CASTER; index++) {
            double progress = index / distance;
            long delay = Math.max(1L, (long) Math.ceil(index / 2.0D));
            tasks.add(new Task(
                    currentTick + delay, expiryTick, TaskType.TRAIL_PARTICLE, dimensionId, null,
                    originX + dx * progress, originY + 1.0D + dy * progress,
                    originZ + dz * progress, 0.0D, 0.0D, 1.0D, List.of()
            ));
        }
        if (tasks.size() < MAX_PENDING_TASKS_PER_CASTER) {
            long hitDelay = Math.max(1L, (long) Math.ceil(1.0D + distance / 2.0D));
            tasks.add(new Task(
                    currentTick + hitDelay, expiryTick, TaskType.HIT, dimensionId, targetId,
                    targetX, targetY, targetZ, damage, range, pitch, safeVisited
            ));
        }
    }

    public static synchronized List<Task> drainDue(UUID casterId, long currentTick, String currentDimensionId) {
        List<Task> tasks = PENDING.get(casterId);
        if (tasks == null || tasks.isEmpty()) return List.of();
        if (currentDimensionId == null
                || tasks.stream().anyMatch(task -> !task.dimensionId().equals(currentDimensionId))) {
            PENDING.remove(casterId);
            return List.of();
        }
        List<Task> due = new ArrayList<>();
        tasks.removeIf(task -> {
            if (task.expiryTick() < currentTick) return true;
            if (task.dueTick() <= currentTick) {
                due.add(task);
                return true;
            }
            return false;
        });
        if (tasks.isEmpty()) PENDING.remove(casterId);
        return List.copyOf(due);
    }

    public static synchronized void clear(UUID casterId) {
        if (casterId != null) PENDING.remove(casterId);
    }

    public static synchronized int pendingCount(UUID casterId) {
        List<Task> tasks = casterId == null ? null : PENDING.get(casterId);
        return tasks == null ? 0 : tasks.size();
    }

    public enum TaskType { TRAIL_PARTICLE, HIT }

    public record Task(
            long dueTick, long expiryTick, TaskType type, String dimensionId, UUID targetId,
            double x, double y, double z, double damage, double range, double pitch, List<UUID> visited
    ) {
        public Task {
            visited = visited == null ? List.of() : List.copyOf(visited);
        }
    }
}
