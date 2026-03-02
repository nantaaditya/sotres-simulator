package com.nantaaditya.simulator.service;

import com.nantaaditya.simulator.dto.MatcherContext;
import com.nantaaditya.simulator.properties.CoreProperties;
import com.nantaaditya.simulator.utils.IsoBridgeRouter;
import com.nantaaditya.simulator.utils.MatcherUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jpos.iso.ISOChannel;
import org.jpos.iso.ISOMsg;
import org.jpos.iso.ISORequestListener;
import org.jpos.iso.ISOSource;
import org.jpos.util.NameRegistrar;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class DestinationRequestListener
    extends BaseService
    implements ISORequestListener {

  private final IsoBridgeRouter isoBridgeRouter;
  private final ISOChannel sourceChannel;
  private final MatcherUtil matcherUtil;
  private final CoreProperties coreProperties;

  private static final String SOURCE = "destination";

  @Override
  public boolean process(ISOSource destinationSource, ISOMsg request) {
    NameRegistrar.register("destinationSource", destinationSource);
    try {
      log.info("#Destination - received message from destination {}", request);

      if (!sourceChannel.isConnected()) {
        sourceChannel.connect();
      }

      if (sourceChannel.isConnected()) {

        // MOCKING
        MatcherContext matcherContext = matcherUtil.get(SOURCE, request.getMTI());
        if (matcherContext != null) {
          log.info("#Destination - using simulator {}", matcherContext);
          if (matcherContext.noResponse()) {
            return true;
          } else {
            Thread.sleep(matcherContext.delayInMillis());
            if (destinationSource instanceof ISOChannel channel && !channel.isConnected()) {
              log.warn("#Destination - destination source is not connected, attempting to send anyway or skip");
            }
            destinationSource.send(matcherUtil.overwriteResponseLocally(request, matcherContext));
          }
          return true;
        }

        // NOT MOCKING
        isoBridgeRouter.fromDestination(destinationSource, request);
        return true;
      }

      return true;
    } catch (Exception e) {
      log.error("#Destination - error processing destination request", e);
      try {
        destinationSource.send(constructErrorResponse(request, "96"));
      } catch (Exception ex) {
        log.error("Failed to send error response", ex);
      }
    }

    return true;
  }

}