// IH323StackService.aidl
package com.pluto.h323.stack;

import com.pluto.h323.stack.IH323StackCallback;
// Declare any non-default types here with import statements

interface IH323StackService {
    boolean registerStackEventListener(in IH323StackCallback listener);
    boolean unregisterStackEventListener(in IH323StackCallback listener);

    boolean startStack(String gkAddr, String gkId, int port, String userAlias);
    boolean stopStack();

    String makeCall(String remoteId, String ipaddress, int port);
    boolean answerCall(String token);
    boolean hangupCall(String token);
}