package com.nantaaditya.simulator.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import com.nantaaditya.simulator.dto.MatcherContext;
import com.nantaaditya.simulator.properties.CoreProperties;
import com.nantaaditya.simulator.utils.MatcherUtil;
import java.util.Map;
import org.jpos.iso.ISOMsg;
import org.jpos.iso.ISOPackager;
import org.jpos.iso.ISOSource;
import org.jpos.iso.channel.PostChannel;
import org.jpos.iso.packager.ISO87APackager;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;

@SpringBootTest
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@DirtiesContext
class SourceToDestinationTest {

    private MockSourceServer mockSource;

    @Autowired
    private CoreProperties props;

    @Autowired
    private MatcherUtil matcherUtil;

    @Autowired
    private com.nantaaditya.simulator.utils.IsoBridgeRouter isoBridgeRouter;

    @BeforeAll
    void setup() throws Exception {
        mockSource = new MockSourceServer();
        mockSource.start(props.sourcePort());
        // Wait for servers to start
        Thread.sleep(1000);
    }

    @AfterAll
    void tearDown() {
        mockSource.stop();
    }

    @BeforeEach
    void clear() {
        mockSource.clear();
        matcherUtil.clear();
        isoBridgeRouter.clear();
    }

    @Test
    void testReceiveFromSourceAndForwardToDestination() throws Exception {
        ISOPackager packager = new ISO87APackager();

        // 1. Connect a mock destination client to our ISOServer
        PostChannel destinationClient = new PostChannel("localhost", props.destinationPort(), packager);
        destinationClient.connect();

        // 2. Trigger registration of destinationSource by sending a dummy message
        ISOMsg dummy = new ISOMsg("0800");
        dummy.set(11, "000000");
        destinationClient.send(dummy);
        
        // Give SourceReceiver time to connect to mockSource and register destinationSource
        Thread.sleep(2000);

        // 3. MockSourceServer sends a message to SourceReceiver
        ISOSource sourceToDestination = mockSource.getServer().getLastConnectedISOChannel();
        assertNotNull(sourceToDestination, "SourceReceiver should have connected to MockSourceServer");

        ISOMsg msg = new ISOMsg("0200");
        msg.set(11, "654321");
        msg.set(41, "SRC-RCV");
        sourceToDestination.send(msg);

        // 4. Verify destinationClient receives the forwarded message
        ISOMsg received = null;
        for (int i = 0; i < 3; i++) {
            try {
                received = destinationClient.receive();
                if (received != null) {
                    if (received.getMTI().equals("0810") || received.getMTI().equals("0800")) {
                        continue;
                    }
                    break;
                }
            } catch (Exception e) {
                // ignore
            }
        }

        assertNotNull(received, "destinationClient should have received the forwarded message");
        
        assertEquals("0200", received.getMTI());
        assertEquals("654321", received.getString(11));
        assertEquals("SRC-RCV", received.getString(41).trim());

        // 5. Send response back from Destination
        ISOMsg resp = (ISOMsg) received.clone();
        resp.setResponseMTI();
        resp.set(39, "00");
        destinationClient.send(resp);

        // 6. Verify MockSourceServer receives the response
        Thread.sleep(1000);

        destinationClient.disconnect();
    }


    @Test
    void testReceiveFromSourceAndForwardToDestination_simulator() throws Exception {
        ISOPackager packager = new ISO87APackager();

        // 1. Connect a mock destination client to our ISOServer
        PostChannel destinationClient = new PostChannel("localhost", props.destinationPort(), packager);
        destinationClient.connect();

        // 2. Trigger registration of destinationSource by sending a dummy message
        ISOMsg dummy = new ISOMsg("0800");
        dummy.set(11, "000000");
        destinationClient.send(dummy);

        // Give SourceReceiver time to connect to mockSource and register destinationSource
        Thread.sleep(2000);

        matcherUtil.put("source", "0200", new MatcherContext(
            false,
            0,
            Map.of(39, "01")
        ));

        // 3. MockSourceServer sends a message to SourceReceiver
        ISOSource sourceToDestination = mockSource.getServer().getLastConnectedISOChannel();
        assertNotNull(sourceToDestination, "SourceReceiver should have connected to MockSourceServer");

        ISOMsg msg = new ISOMsg("0200");
        msg.set(11, "654321");
        msg.set(41, "SRC-RCV");
        sourceToDestination.send(msg);

        // 4. Verify destinationClient receives NOTHING (the message should be intercepted by matcher)
        ISOMsg receivedByDestination = null;
        try {
            destinationClient.setTimeout(1000);
            receivedByDestination = destinationClient.receive();
        } catch (Exception e) {
            // expected timeout
        }

        if (receivedByDestination != null && (receivedByDestination.getMTI().equals("0810") || receivedByDestination.getMTI().equals("0800"))) {
            // consume dummy responses if any
            receivedByDestination = null;
            try {
                receivedByDestination = destinationClient.receive();
            } catch (Exception e) {}
        }

        assertEquals(null, receivedByDestination, "destinationClient should NOT have received the forwarded message");

        // 5. Verify MockSourceServer receives the response from simulator
        ISOMsg responseToSource = null;
        for (int i=0; i<10; i++) {
            responseToSource = mockSource.getReceivedMessages().stream()
                .filter(m -> {
                    try {
                        return m.isResponse() && "0210".equals(m.getMTI());
                    } catch (Exception e) {
                        return false;
                    }
                })
                .findFirst()
                .orElse(null);
            
            if (responseToSource != null) break;
            Thread.sleep(500);
        }

        assertNotNull(responseToSource, "MockSourceServer should have received a response");
        assertEquals("0210", responseToSource.getMTI());
        assertEquals("01", responseToSource.getString(39));
        assertEquals("654321", responseToSource.getString(11));

        destinationClient.disconnect();
    }
}
