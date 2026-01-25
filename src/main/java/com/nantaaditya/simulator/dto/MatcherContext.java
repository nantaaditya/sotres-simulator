package com.nantaaditya.simulator.dto;

import java.util.Map;

public record MatcherContext(
    boolean noResponse,
    int delayInMillis,
    Map<Integer, String> matcherOverwrite
) {

}
