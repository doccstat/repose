package com.lixingchi.repose;

import java.lang.reflect.Method;
import java.util.*;
import org.junit.Test;
import static org.junit.Assert.*;

public class PowerMenuTest {
    public void reboot(boolean safeMode) { fail("re-entered the hooked reboot"); }
    public void shutdown() { fail("re-entered the hooked shutdown"); }
    @Test public void eachPressPausesThenCallsTheExactOriginalOffCallerOnce() throws Exception {
        EngineTest.Harness h = new EngineTest.Harness(); h.configure("power_menu_enabled", true, "profile", "17:21");
        for (Method method : new Method[]{getClass().getMethod("reboot", boolean.class), getClass().getMethod("shutdown")}) {
            Queue<Runnable> work = new ArrayDeque<>(); List<String> events = new ArrayList<>();
            PowerMenu menu = new PowerMenu(work::add, action -> {
                try {
                    var permit = h.engine.powerMenu(action); h.execute(); assertTrue(permit.isDone());
                    events.add("pause:" + action); return permit.get();
                } catch (Exception e) { throw new AssertionError(e); }
            }, (target, receiver, args) -> {
                assertSame(method, target); assertSame(this, receiver);
                if (target.getName().equals("reboot")) assertArrayEquals(new Object[]{false}, args); else assertNull(args);
                events.add("stock:" + target.getName());
            }, (action, error) -> { assertNull(error); events.add("sent:" + action); });
            Object[] args = method.getParameterCount() == 1 ? new Object[]{false} : null;
            assertTrue(menu.intercept(method, this, args)); assertTrue(menu.intercept(method, this, args));
            if (args != null) args[0] = true;
            assertTrue(events.isEmpty()); work.remove().run(); assertTrue(work.isEmpty());
            String op = method.getName(); assertEquals(List.of("pause:" + op, "stock:" + op, "sent:" + op), events);
        }
        assertEquals(2, h.pauses); assertEquals(0, h.reboots);
    }
    @Test public void denialAndDispatchFailureDoNotBlockTheNextPress() throws Exception {
        List<String> events = new ArrayList<>();
        PowerMenu menu = new PowerMenu(Runnable::run, action -> { events.add(action); return action.equals("reboot"); },
                (method, receiver, args) -> { throw new IllegalStateException(); }, (action, failure) -> {
                    assertTrue(failure instanceof IllegalStateException); events.add("failed:" + action);
                });
        Method reboot = getClass().getMethod("reboot", boolean.class);
        assertFalse(menu.intercept(reboot, this, new Object[]{true})); assertTrue(events.isEmpty());
        assertTrue(menu.intercept(getClass().getMethod("shutdown"), this, null));
        assertTrue(menu.intercept(reboot, this, new Object[]{false})); assertTrue(menu.intercept(reboot, this, new Object[]{false}));
        assertEquals(List.of("shutdown", "reboot", "failed:reboot", "reboot", "failed:reboot"), events);
    }
}
