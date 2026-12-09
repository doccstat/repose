package com.lixingchi.repose;

import java.util.*;
import org.junit.Test;
import static org.junit.Assert.*;

public class PowerMenuTest {
    @Test public void waitsOffCallerAndForwardsTheOriginalOnlyOnce() {
        Queue<Runnable> work = new ArrayDeque<>();
        List<String> calls = new ArrayList<>();
        PowerMenu menu = new PowerMenu(work::add, action -> { calls.add("prepare:" + action); return true; });
        Runnable shutdown = () -> {
            assertFalse(menu.intercept(false, "shutdown", () -> fail("recursion")));
            calls.add("stock:shutdown");
        };
        assertTrue(menu.intercept(false, "shutdown", shutdown));
        assertTrue(menu.intercept(false, "reboot", () -> fail("duplicate")));
        assertTrue(calls.isEmpty()); work.remove().run(); assertTrue(work.isEmpty());
        assertEquals(List.of("prepare:shutdown", "stock:shutdown"), calls);
    }
    @Test public void abortReleasesTheNextPressAndSafeModeDoesNotPrepare() {
        List<String> calls = new ArrayList<>();
        PowerMenu menu = new PowerMenu(Runnable::run, action -> { calls.add(action); return false; });
        Runnable denied = () -> fail("unexpected original");
        assertFalse(menu.intercept(true, "reboot", denied));
        assertTrue(menu.intercept(false, "reboot", denied));
        assertTrue(menu.intercept(false, "shutdown", denied));
        assertEquals(List.of("reboot", "shutdown"), calls);
    }
}
