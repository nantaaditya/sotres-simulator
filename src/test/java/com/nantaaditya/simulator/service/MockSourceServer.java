package com.nantaaditya.simulator.service;

import java.util.ArrayList;
import java.util.List;
import org.jpos.iso.ISOMsg;
import org.jpos.iso.ISOPackager;
import org.jpos.iso.ISORequestListener;
import org.jpos.iso.ISOServer;
import org.jpos.iso.ISOSource;
import org.jpos.iso.channel.PostChannel;
import org.jpos.iso.packager.ISO87APackager;
import org.jpos.util.ThreadPool;

public class MockSourceServer implements ISORequestListener {

    private ISOServer server;
    private List<ISOMsg> receivedMessages = new ArrayList<>();

    public void start(int port) throws Exception {
        ISOPackager packager = new ISO87APackager();
        PostChannel channel = new PostChannel(packager);

        server = new ISOServer(port, channel, new ThreadPool(5, 20));
        server.setConfiguration(new org.jpos.core.SimpleConfiguration());
        server.addISORequestListener(this);

        Thread t = new Thread(server, "mock-source-server");
        t.setDaemon(true);
        t.start();
    }

    public void stop() {
        if (server != null) {
            server.shutdown();
        }
    }

    public ISOServer getServer() {
        return server;
    }

    public List<ISOMsg> getReceivedMessages() {
        return receivedMessages;
    }

    public void clear() {
        receivedMessages.clear();
    }

    @Override
    public boolean process(ISOSource source, ISOMsg request) {
        try {
            receivedMessages.add(request);
            if (!request.isRequest()) {
                return true;
            }
            ISOMsg resp = (ISOMsg) request.clone();
            resp.setResponseMTI();
            resp.set(39, "00"); // approved
            source.send(resp);
        } catch (Exception e) {
            e.printStackTrace();
        }
        return true;
    }
}
