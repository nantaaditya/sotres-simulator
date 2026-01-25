package com.nantaaditya.simulator.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "apps.core")
public record CoreProperties(
    String sourceHost,
    int sourcePort,
    int destinationPort,
    int timeout
) {

}
