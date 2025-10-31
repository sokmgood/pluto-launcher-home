package com.pluto.pjsip2.stack;

import android.util.Log;

import org.pjsip.pjsua2.AccountConfig;
import org.pjsip.pjsua2.ContainerNode;

public class SipAccountConfig {
    private static final String TAG = SipAccountConfig.class.getSimpleName();
    public AccountConfig accountConfig = new AccountConfig();

    public void readObject(ContainerNode node)
    {
        try {
            ContainerNode acc_node = node.readContainer("Account");
            accountConfig.readObject(acc_node);
        } catch (Exception e) {
            Log.e(TAG, "Error reading account config", e);
        }
    }

    public void writeObject(ContainerNode node)
    {
        try {
            ContainerNode acc_node = node.writeNewContainer("Account");
            accountConfig.writeObject(acc_node);
        } catch (Exception e) {
            Log.e(TAG, "Error writing account config", e);
        }
    }
}
