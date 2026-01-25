package com.nantaaditya.simulator.dto;

public record MatcherRequest(
    String source,
    String mti,
    MatcherContext context
) {

}
