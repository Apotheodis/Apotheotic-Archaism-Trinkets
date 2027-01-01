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

    public static synchronized void schedule(UUID playerId, long dueTick, int sourceModeId) {
        PENDING.computeIfAbsent(playerId, ignored -> new ArrayList<>())
                .add(new PendingCast(dueTick, sourceModeId));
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

    public record PendingCast(long dueTick, int sourceModeId) {}
}
