// IDoorService.aidl
package com.pluto.hn.home;

import com.pluto.hn.home.IWsServiceCallback;

interface IWsService {
    boolean registerCallback(IWsServiceCallback callback);
    boolean unregisterCallback(IWsServiceCallback callback);
    boolean isConnected();
    boolean isGatewayConnected();
    boolean sendResponse(String functionId, boolean result);
    String sendRequest(String functionId, String request);
    String notifyRestart(String reason);
    String notifyEmergencySet(boolean set, String type, String location, String description);
    String notifyVisitor(String path, String fileName);
    String notifyLobbyEntry(String method, String dong, String ho, String cardNo, String entranceFlag);
    String notifyPasswordChange(String type, String oldPwd, String newPwd);
    String requestWeatherInfo();
    void reconnect();
}