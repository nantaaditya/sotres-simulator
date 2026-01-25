package com.nantaaditya.simulator.configuration;

import com.nantaaditya.simulator.properties.CoreProperties;
import com.nantaaditya.simulator.service.DestinationRequestListener;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jpos.core.SimpleConfiguration;
import org.jpos.iso.ISOChannel;
import org.jpos.iso.ISOPackager;
import org.jpos.iso.ISOServer;
import org.jpos.iso.channel.PostChannel;
import org.jpos.iso.packager.ISO87APackager;
import org.jpos.util.Logger;
import org.jpos.util.ThreadPool;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Slf4j
@Configuration
@RequiredArgsConstructor
public class CoreConfiguration {

  private final CoreProperties props;

  @Bean
  public Logger jposLogger() {
    Logger logger = new Logger();
    logger.addListener(new Log4JConfiguration());
    return logger;
  }

  @Bean
  public ISOChannel sourceChannel() throws Exception {
    ISOPackager packager = new ISO87APackager();
    PostChannel channel = new PostChannel(props.sourceHost(), props.sourcePort(), packager);
    channel.setTimeout(props.timeout());
    channel.setLogger(jposLogger(), "source-channel");
    return channel;
  }

  /**
   * ISOServer accepts connections from Destination as a SERVER
   */
  @Bean(destroyMethod = "shutdown")
  public ISOServer destinationServer(DestinationRequestListener listener) throws Exception {
    ISOPackager packager = new ISO87APackager();
    PostChannel channel = new PostChannel(packager);
    channel.setTimeout(props.timeout());
    channel.setLogger(jposLogger(), "destination-channel");

    ISOServer server = new ISOServer(
        props.destinationPort(),
        channel,
        new ThreadPool(10, 100)
    );

    SimpleConfiguration cfg = new SimpleConfiguration();
    cfg.put("keep-channels", "false");

    server.setConfiguration(cfg);
    server.setLogger(jposLogger(), "destination-server");
    server.addISORequestListener(listener);

    Thread t = new Thread(server, "destination-server");
    t.setDaemon(true);
    t.start();

    log.info("Destination ISOServer started on port {}", props.destinationPort());
    return server;
  }
}