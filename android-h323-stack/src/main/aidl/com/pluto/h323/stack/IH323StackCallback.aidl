// IH323StackCallback.aidl
package com.pluto.h323.stack;

import com.pluto.h323.stack.event.StackEventArgs;
import com.pluto.h323.stack.event.InviteEventArgs;

interface IH323StackCallback {
    oneway void onStackStateChanged(in StackEventArgs args);
    oneway void onInviteStateChanged(in InviteEventArgs args);
}