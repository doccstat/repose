package com.lixingchi.repose;

import java.lang.reflect.Method;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.BiConsumer;
import java.util.function.Predicate;

/** Defers only the final SystemUI Binder call. The engine never reissues that call. */
final class PowerMenu {
    private final Executor worker;
    private final Predicate<String> mayProceed;
    private final AtomicBoolean pending = new AtomicBoolean();
    interface Original { void invoke(Method method, Object receiver, Object[] args) throws Throwable; }
    private final Original original;
    private final BiConsumer<String, Throwable> result;

    PowerMenu(Executor worker, Predicate<String> mayProceed, BiConsumer<String, Throwable> result) {
        // A reflective call on the intercepted proxy would go through the hook again.
        this(worker, mayProceed, de.robv.android.xposed.XposedBridge::invokeOriginalMethod, result);
    }
    PowerMenu(Executor worker, Predicate<String> mayProceed, Original original, BiConsumer<String, Throwable> result) {
        this.worker = worker; this.mayProceed = mayProceed; this.original = original; this.result = result;
    }

    boolean intercept(Method method, Object receiver, Object[] args) {
        String action = method.getName();
        // Safe mode has a later Android confirmation, so this isn't a committed restart.
        if (action.equals("reboot") && (boolean)args[0]) return false;
        if (pending.compareAndSet(false, true)) {
            Object[] saved = args == null ? null : args.clone();
            worker.execute(() -> {
                Throwable failure = null;
                try {
                    if (!mayProceed.test(action)) return;
                    try { original.invoke(method, receiver, saved); }
                    catch (Throwable error) { failure = error; }
                } finally { pending.set(false); }
                result.accept(action, failure);
            });
        }
        return true;
    }
}
