

#ifndef DEVICEMANAGER_SERIAL_BLE_H
#define DEVICEMANAGER_SERIAL_BLE_H


#include <cstdio>
#include <string>

using namespace std;

class SerialBLE {

public:
    SerialBLE(int hw_rev);
    virtual ~SerialBLE();
    bool isEnabled() const;
    bool isOpen() const;
    bool openDevice();
    bool activateRequest() const;
    bool setBeepOn() const;
    bool writeAlive() const;
    bool writeData(std::string data);
    bool writeAck();
    std::string readOnce(int delay) const;

    bool waitForAnswer(std::string answer, int wait=10);
    bool waitForAnswer2(std::string answer, int wait=10);

    bool writeCommand(int8_t *, int length, std::string command);

private:

    static uint8_t calcCheckSum(uint8_t *buf, int len) ;
    std::string parseData(uint8_t* buf, int len) const;

    bool sendMsg(uint8_t* buf, int len) const;

    bool mDisabled;
    int mFd;
    string mPort;

    bool writeAck() const;
    bool writeAck(uint8_t target) const;

};

#endif //DEVICEMANAGER_SERIAL_BLE_H
