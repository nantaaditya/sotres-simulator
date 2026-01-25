package com.nantaaditya.simulator.api;

import com.nantaaditya.simulator.dto.MatcherContext;
import com.nantaaditya.simulator.dto.MatcherRequest;
import com.nantaaditya.simulator.utils.MatcherUtil;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/matcher")
@RequiredArgsConstructor
public class MatcherController {

  private final MatcherUtil matcherUtil;

  @PostMapping(
      consumes = MediaType.APPLICATION_JSON_VALUE,
      produces = MediaType.TEXT_PLAIN_VALUE
  )
  public ResponseEntity<Boolean> create(@RequestBody MatcherRequest matcherRequest) {
    matcherUtil.put(matcherRequest.source(), matcherRequest.mti(), matcherRequest.context());
    return ResponseEntity.ok(Boolean.TRUE);
  }

  @GetMapping(
      produces = MediaType.APPLICATION_JSON_VALUE
  )
  public ResponseEntity<Map<String, Map<String, MatcherContext>>> get() {
    return ResponseEntity.ok(matcherUtil.getMatchers());
  }
}
