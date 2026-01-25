package com.nantaaditya.simulator.utils;

import com.nantaaditya.simulator.dto.MatcherContext;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import lombok.extern.slf4j.Slf4j;
import org.jpos.iso.ISOChannel;
import org.jpos.iso.ISOMsg;
import org.jpos.iso.ISOSource;
import org.jpos.util.NameRegistrar;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class IsoBridgeRouter implements DisposableBean {

  private final ISOChannel sourceChannel;
  private final MatcherUtil matcherUtil;
  private final Map<String, ISOSource> sourceToDestination = new ConcurrentHashMap<>();
  private final Map<String, ISOSource> destinationToSource = new ConcurrentHashMap<>();
  private volatile boolean running = true;

  private static final String SOURCE = "source";

  public IsoBridgeRouter(ISOChannel sourceChannel, MatcherUtil matcherUtil) {
    this.sourceChannel = sourceChannel;
    this.matcherUtil = matcherUtil;
    startSourceReader();
  }

  @Override
  public void destroy() {
    running = false;
  }

  public void clear() {
    sourceToDestination.clear();
    destinationToSource.clear();
  }

  // DESTINATION → SOURCE
  public void fromDestination(ISOSource dest, ISOMsg msg) throws Exception {
    if (msg.isRequest()) {
      destinationToSource.put(key(msg), dest);
      sourceChannel.send(msg);
    } else {
      sourceToDestination.remove(key(msg));
      sourceChannel.send(msg);
    }
  }

  /* SOURCE → DESTINATION */
  private void startSourceReader() {
    new Thread(() -> {
      while (running) {
        try {
          if (!sourceChannel.isConnected()) {
            sourceChannel.connect();
          }

          if (sourceChannel.isConnected()) {
            ISOMsg msg = sourceChannel.receive();
            if (msg == null)
              continue;

            // SOURCE initiated
            if (msg.isRequest()) {
              MatcherContext matcherContext = matcherUtil.get(SOURCE, msg.getMTI());
              if (matcherContext != null) {
                log.info("#Source - using simulator {}", matcherContext);
                if (matcherContext.noResponse()) {
                  continue;
                } else {
                  Thread.sleep(matcherContext.delayInMillis());
                  sourceChannel.send(matcherUtil.overwriteResponseLocally(msg, matcherContext));
                }
              } else {
                sourceToDestination.put(key(msg), (ISOSource) sourceChannel);
                ISOSource destinationSource = NameRegistrar.getIfExists("destinationSource");
                if (destinationSource != null) {
                  destinationSource.send(msg);
                }
              }
            } else {
              // SOURCE response
              ISOSource destinationSource = destinationToSource.remove(key(msg));
              if (destinationSource != null) {
                destinationSource.send(msg);
              }
            }
          }
        } catch (Exception e) {
          log.error("#Source - Source channel error", e);
          try {
            Thread.sleep(1000); // Wait before retrying
          } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
          }
        }
      }
    }, "source-reader").start();
  }

  private String key(ISOMsg m) {
    String stan = m.getString(11);
    String rrn = m.getString(37);
    return (stan == null ? "" : stan) + "-" + (rrn == null ? "" : rrn);
  }
}
