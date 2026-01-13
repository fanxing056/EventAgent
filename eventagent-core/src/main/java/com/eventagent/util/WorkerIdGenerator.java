package com.eventagent.util;

import java.lang.management.ManagementFactory;
import java.net.InetAddress;
import java.util.UUID;

public class WorkerIdGenerator {

    private static final String WORKER_ID;

    static {
        String hostname = "unknown";
        try {
            hostname = InetAddress.getLocalHost().getHostName();
        } catch (Exception e) {
            // Use default
        }

        String pid = ManagementFactory.getRuntimeMXBean().getName().split("@")[0];

        WORKER_ID = hostname + "-" + pid + "-" + UUID.randomUUID().toString().substring(0, 8);
    }

    public static String generate() {
        return WORKER_ID;
    }
}
