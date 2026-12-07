package org.firstinspires.ftc.teamcode;

import static org.junit.Assert.*;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

import org.firstinspires.ftc.teamcode.core.Robot;
import org.firstinspires.ftc.teamcode.diagnostics.LoopProfiler;
import org.firstinspires.ftc.teamcode.diagnostics.RunTrace;
import org.firstinspires.ftc.teamcode.localization.Pose;
import org.firstinspires.ftc.teamcode.subsystems.Shooter;
import org.firstinspires.ftc.teamcode.subsystems.Transfer;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

public class RunTraceTest {
    @Rule public TemporaryFolder temp = new TemporaryFolder();

    @Test public void droppedTicksDoNotOverwriteCompletedTimingOfRetainedRows() throws Exception {
        RunTrace trace = new RunTrace(1);
        LoopProfiler profiler = new LoopProfiler(4, 30);
        Robot.Cycle cycle = new Robot.Cycle();
        Shooter.Sample sample = new Shooter.Sample();
        Pose pose = new Pose();
        Transfer.Input piece = new Transfer.Input();
        long[] phases = new long[LoopProfiler.Metric.values().length];
        Arrays.fill(phases, -1);
        phases[LoopProfiler.Metric.READ.ordinal()] = 5;
        cycle.sequence = 1;
        cycle.startNanos = 100;
        trace.add(cycle, phases, null, sample, pose, false, null, piece, 0, Transfer.Output.SAFE);
        phases[LoopProfiler.Metric.LOG.ordinal()] = 7;
        phases[LoopProfiler.Metric.TELEMETRY.ordinal()] = 8;
        trace.completeTiming(1, 32, phases, true);
        profiler.add(phases, 32, 0);

        cycle.sequence = 2;
        cycle.startNanos = 140;
        trace.add(cycle, phases, null, sample, pose, false, null, piece, 0, Transfer.Output.SAFE);
        trace.completeTiming(2, 26, phases, false);
        profiler.add(phases, 26, 40);

        File csv = trace.write(temp.getRoot(), "test", "LOOP_BENCH", null, "AUTO", "passive", profiler, null, -1);
        List<String> lines = Files.readAllLines(csv.toPath(), StandardCharsets.UTF_8);
        assertTrue(lines.get(0).contains("sdk=12.0.0"));
        assertTrue(lines.get(0).contains("dropped=1"));
        assertTrue(lines.get(1).contains("longest_overrun_streak=2"));
        List<String> data = lines.stream().filter(line -> !line.startsWith("#")).collect(Collectors.toList());
        assertEquals(2, data.size());
        List<String> labels = Arrays.asList(data.get(0).split(","));
        String[] row = data.get(1).split(",");
        assertEquals(labels.size(), row.length);
        assertEquals("1", row[labels.indexOf("tick")]);
        assertEquals("32", row[labels.indexOf("work_ns")]);
        assertEquals("7", row[labels.indexOf("logging_ns")]);
        assertEquals("8", row[labels.indexOf("telemetry_ns")]);
        assertEquals("1", row[labels.indexOf("overrun")]);
    }
    @Test public void loggingOffStillExportsRunTimingMetadata() throws Exception {
        RunTrace trace = new RunTrace(0);
        LoopProfiler profiler = new LoopProfiler(4, 30);
        profiler.add(null, 12, 0);
        File csv = trace.write(temp.getRoot(), "test", "LOOP_BENCH", null, "AUTO", "passive", profiler, null, -1);
        List<String> lines = Files.readAllLines(csv.toPath(), StandardCharsets.UTF_8);
        assertTrue(lines.get(0).contains("retained=0,capacity=0"));
        assertTrue(lines.get(1).contains("ticks=1"));
        assertEquals(1, lines.stream().filter(line -> !line.startsWith("#")).count());
    }

}
