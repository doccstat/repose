package com.lixingchi.repose;

import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Predicate;

/** Defers only the final SystemUI Binder call. The engine never reissues that call. */
final class PowerMenu {
    private final Executor worker;
    private final Predicate<String> mayProceed;
    private final AtomicBoolean pending = new AtomicBoolean();
    private final ThreadLocal<Boolean> forwarding = new ThreadLocal<>();

    PowerMenu(Executor worker, Predicate<String> mayProceed) { this.worker = worker; this.mayProceed = mayProceed; }

    boolean intercept(boolean safeMode, String action, Runnable original) {
        // Safe mode has a later Android confirmation, so this isn't a committed restart.
        if (safeMode || Boolean.TRUE.equals(forwarding.get())) return false;
        if (pending.compareAndSet(false, true)) {
            worker.execute(() -> {
                try {
                    if (mayProceed.test(action)) {
                        forwarding.set(true);
                        original.run();
                    }
                } finally { forwarding.remove(); pending.set(false); }
            });
        }
        return true;
    }
}
