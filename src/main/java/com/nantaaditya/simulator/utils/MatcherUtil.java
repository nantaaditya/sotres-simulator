package com.nantaaditya.simulator.utils;

import com.nantaaditya.simulator.dto.MatcherContext;
import java.util.Map;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.jpos.iso.ISOMsg;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class MatcherUtil {

  // [source, [mti, context]]
  @Getter
  private final Map<String, Map<String, MatcherContext>> matchers = new ConcurrentHashMap();

  public MatcherUtil() {
    put("source", "0800", new MatcherContext(
        false,
        0,
        Map.of(39, "00")
    ));

    put("destination", "0800", new MatcherContext(
        false,
        0,
        Map.of(39, "00")
    ));
  }

  public void clear() {
    matchers.clear();
  }

  public void put(String source, String mti, MatcherContext context) {
    Map<String, MatcherContext> contexts = matchers.getOrDefault(
        source,
        new ConcurrentHashMap<>()
    );

    contexts.put(
        mti,
        context
    );

    matchers.put(source, contexts);
  }

  public MatcherContext get(String source, String mti) {
    return matchers.getOrDefault(source, new ConcurrentHashMap<>())
        .getOrDefault(mti, null);
  }

  public ISOMsg overwriteResponseLocally(ISOMsg request, MatcherContext matcherContext) {
    try {
      ISOMsg response = (ISOMsg) request.clone();
      response.setResponseMTI();

      if (matcherContext == null) {
        response.set(39, "91");
      } else {
        for (Entry<Integer, String> entry : matcherContext.matcherOverwrite().entrySet()) {
          response.set(entry.getKey(), entry.getValue());
        }
      }
      return response;
    } catch (Exception e) {
      return request;
    }
  }
}
