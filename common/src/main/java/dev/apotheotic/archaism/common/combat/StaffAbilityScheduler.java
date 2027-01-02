package dev.apotheotic.archaism.common.combat;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Short-lived server-side queue for delayed staff casts (7- and 16-tick source timings). */
public final class StaffAbilityScheduler {
    private static final Map<UUID, List<PendingCast>> PENDING = new HashMap<>();

    private StaffAbilityScheduler() {}

    /** Drops every pending delayed cast and feedback task when a player dies or disconnects. */
    public static synchronized void clear(UUID playerId) {
        if (playerId != null) PENDING.remove(playerId);
    }

    public static synchronized void schedule(UUID playerId, long dueTick, int sourceModeId) {
        PENDING.computeIfAbsent(playerId, ignored -> new ArrayList<>())
                .add(new PendingCast(dueTick, sourceModeId, TaskType.STAFF_MODE));
    }

    /** Schedules the delayed portal cue after a successful forward teleport. */
    public static synchronized void scheduleTeleportArrivalFeedback(UUID playerId, long dueTick) {
        PENDING.computeIfAbsent(playerId, ignored -> new ArrayList<>())
                .add(new PendingCast(dueTick, -1, TaskType.TELEPORT_ARRIVAL_FEEDBACK));
    }

    public static synchronized List<PendingCast> drainDue(UUID playerId, long currentTick) {
        List<PendingCast> scheduled = PENDING.get(playerId);
        if (scheduled == null || scheduled.isEmpty()) return List.of();

        List<PendingCast> due = new ArrayList<>();
        scheduled.removeIf(cast -> {
            if (cast.dueTick() <= currentTick) {
                due.add(cast);
                return true;
            }
            return false;
        });
        if (scheduled.isEmpty()) PENDING.remove(playerId);
        return List.copyOf(due);
    }

    public enum TaskType {
        STAFF_MODE,
        TELEPORT_ARRIVAL_FEEDBACK
    }

    public record PendingCast(long dueTick, int sourceModeId, TaskType taskType) {}
}
