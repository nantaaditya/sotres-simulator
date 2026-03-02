package com.nantaaditya.simulator.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.nantaaditya.simulator.dto.MatcherContext;
import com.nantaaditya.simulator.properties.CoreProperties;
import com.nantaaditya.simulator.utils.MatcherUtil;
import java.net.SocketTimeoutException;
import java.util.Map;
import org.jpos.iso.ISOMsg;
import org.jpos.iso.ISOPackager;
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
class DestinationToSourceTest {

    private MockSourceServer mockSource;

    @Autowired
    private CoreProperties props;

    @Autowired
    private MatcherUtil matcherUtil;

    @Autowired
    private com.nantaaditya.simulator.utils.IsoBridgeRouter isoBridgeRouter;

    @BeforeAll
    void startMockSource() throws Exception {
        mockSource = new MockSourceServer();
        mockSource.start(props.sourcePort());

        // give servers time to boot
        Thread.sleep(1000);
    }

    @AfterAll
    void shutdown() {
        mockSource.stop();
    }

    @BeforeEach
    void clear() {
        mockSource.clear();
        matcherUtil.clear();
        isoBridgeRouter.clear();
        matcherUtil.put("destination", "0800", new MatcherContext(
            false,
            0,
            Map.of(39, "00")
        ));
    }

    @Test
    void destinationToSourceRoundTrip_shouldReturnApproved() throws Exception {
        ISOPackager packager = new ISO87APackager();

        // Destination client connects to YOUR APP
        PostChannel destinationClient =
            new PostChannel("localhost", props.destinationPort(), packager);

        destinationClient.connect();

        ISOMsg request = new ISOMsg("0200");
        request.set(11, "123456");
        request.set(41, "TERMID01");
        request.set(3, "000000");
        request.set(4, "000000010000");

        destinationClient.send(request);

        ISOMsg response = destinationClient.receive();

        assertNotNull(response);
        assertEquals("0210", response.getMTI());
        assertEquals("00", response.getString(39));

        destinationClient.disconnect();
    }

    @Test
    void destinationToSourceRoundTrip_networkMessage() throws Exception {
        ISOPackager packager = new ISO87APackager();

        // Destination client connects to YOUR APP
        PostChannel destinationClient =
            new PostChannel("localhost", props.destinationPort(), packager);

        destinationClient.connect();

        ISOMsg request = new ISOMsg("0800");
        request.set(3, "000000");
        request.set(4, "000000010000");
        request.set(11, "123456");
        request.set(41, "TERMID01");
        request.set(70, "301");

        destinationClient.send(request);

        ISOMsg response = destinationClient.receive();

        assertNotNull(response);
        assertEquals("0810", response.getMTI());
        assertEquals("00", response.getString(39));

        destinationClient.disconnect();
    }

    @Test
    void destinationToSourceRoundTrip_networkMessage_lateResponse() throws Exception {
        ISOPackager packager = new ISO87APackager();

        // Destination client connects to YOUR APP
        PostChannel destinationClient =
            new PostChannel("localhost", props.destinationPort(), packager);
        destinationClient.setTimeout(1000);
        destinationClient.connect();


        matcherUtil.put("destination", "0800", new MatcherContext(
            false,
            2_000,
            Map.of(39, "00")
        ));

        ISOMsg request = new ISOMsg("0800");
        request.set(3, "000000");
        request.set(4, "000000010000");
        request.set(11, "123456");
        request.set(41, "TERMID01");
        request.set(70, "301");

        destinationClient.send(request);

        assertThrows(SocketTimeoutException.class, () -> destinationClient.receive());

        // Wait for the simulator response to be sent before disconnecting
        Thread.sleep(3000);

        destinationClient.disconnect();
    }
}
