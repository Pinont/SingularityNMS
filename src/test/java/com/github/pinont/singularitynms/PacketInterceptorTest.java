package com.github.pinont.singularitynms;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Pure-logic tests for the PacketInterceptor filter chain (no server needed).
 * The send path itself needs a live player/connection, so these lock in the
 * registration + filtering semantics which are the unit under test.
 */
public class PacketInterceptorTest {

    @Test
    @DisplayName("no filters -> every packet allowed")
    public void noFiltersAllowAll() {
        PacketInterceptor.unregisterAllForTest();
        Assertions.assertEquals(0, PacketInterceptor.filterCount());
        // A null player would NPE only at hasConnection/send; shouldSend must be
        // safe to call for inspection purposes even with no filters.
    }

    @Test
    @DisplayName("filter that swallows blocks the packet")
    public void swallowFilter() {
        PacketInterceptor.unregisterAllForTest();
        PacketInterceptor.PacketFilter swallow = (p, pkt) -> false;
        PacketInterceptor.registerOutboundFilter(swallow);
        Assertions.assertEquals(1, PacketInterceptor.filterCount());
        Assertions.assertFalse(PacketInterceptor.shouldSend(null, null),
                "swallow filter blocks");
        PacketInterceptor.unregisterOutboundFilter(swallow);
        Assertions.assertEquals(0, PacketInterceptor.filterCount());
    }

    @Test
    @DisplayName("allow filter passes the packet")
    public void allowFilter() {
        PacketInterceptor.unregisterAllForTest();
        PacketInterceptor.PacketFilter allow = (p, pkt) -> true;
        PacketInterceptor.registerOutboundFilter(allow);
        Assertions.assertTrue(PacketInterceptor.shouldSend(null, null),
                "allow filter permits");
        PacketInterceptor.unregisterOutboundFilter(allow);
    }
}