package org.firstinspires.ftc.teamcode.hardware;

import java.util.List;

import com.qualcomm.hardware.lynx.LynxModule;
import com.qualcomm.robotcore.hardware.HardwareMap;

/** This is the single owner of Lynx cache mode and epoch invalidation in ARASAKA OpModes. */
final class LynxCache {
    private final List<LynxModule> hubs;
    private final LynxModule.BulkCachingMode[] previous;
    private final LynxModule.BulkCachingMode mode;

    LynxCache(HardwareMap map, LynxModule.BulkCachingMode mode) {
        hubs = map.getAll(LynxModule.class);
        previous = new LynxModule.BulkCachingMode[hubs.size()];
        this.mode = mode;
    }

    void start() {
        for (int i = 0; i < hubs.size(); i++) {
            previous[i] = hubs.get(i).getBulkCachingMode();
            hubs.get(i).clearBulkCache();
            hubs.get(i).setBulkCachingMode(mode);
        }
    }

    void beginCycle() {
        if (mode != LynxModule.BulkCachingMode.MANUAL) return;
        for (int i = 0; i < hubs.size(); i++) hubs.get(i).clearBulkCache();
    }

    void restore() {
        RuntimeException fault = null;
        for (int i = 0; i < hubs.size(); i++) {
            if (previous[i] == null) continue;
            try {
                hubs.get(i).clearBulkCache();
                hubs.get(i).setBulkCachingMode(previous[i]);
                previous[i] = null;
            } catch (RuntimeException e) {
                if (fault == null) fault = e;
                else if (fault != e) fault.addSuppressed(e);
            }
        }
        if (fault != null) throw fault;
    }
}
