package com.nantaaditya.simulator.service;

import org.jpos.iso.ISOException;
import org.jpos.iso.ISOMsg;

public class BaseService {

  protected ISOMsg constructErrorResponse(ISOMsg request, String responseCode) {
    ISOMsg response = (ISOMsg) request.clone();
    try {
      response.setResponseMTI();
      response.set(39, responseCode);
      return response;
    } catch (ISOException e) {
      return response;
    }
  }
}
