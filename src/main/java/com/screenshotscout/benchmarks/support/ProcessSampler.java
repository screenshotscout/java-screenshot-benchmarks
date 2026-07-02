package com.screenshotscout.benchmarks.support;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import oshi.SystemInfo;
import oshi.software.os.OSProcess;
import oshi.software.os.OperatingSystem;

public final class ProcessSampler {
    private final OperatingSystem os;
    private final int rootPid;

    public ProcessSampler(long rootPid) {
        this.os = new SystemInfo().getOperatingSystem();
        this.rootPid = (int) rootPid;
    }

    public Sample sample() {
        if (rootPid <= 0) {
            return new Sample(0, 0.0);
        }
        Set<Integer> visited = new HashSet<>();
        long rss = 0;
        double cpu = 0.0;
        OSProcess root = os.getProcess(rootPid);
        if (root != null && visited.add(root.getProcessID())) {
            rss += root.getResidentMemory();
            cpu += (root.getKernelTime() + root.getUserTime()) / 1000.0;
        }
        List<OSProcess> descendants = os.getDescendantProcesses(
                rootPid,
                OperatingSystem.ProcessFiltering.ALL_PROCESSES,
                OperatingSystem.ProcessSorting.PID_ASC,
                0
        );
        for (OSProcess process : descendants) {
            if (visited.add(process.getProcessID())) {
                rss += process.getResidentMemory();
                cpu += (process.getKernelTime() + process.getUserTime()) / 1000.0;
            }
        }
        return new Sample(rss, cpu);
    }

    public record Sample(long rssBytes, double cpuSeconds) {
    }
}
