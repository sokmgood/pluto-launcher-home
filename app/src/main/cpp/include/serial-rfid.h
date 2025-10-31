

#ifndef DEVICEMANAGER_SERIAL_RFID_H
#define DEVICEMANAGER_SERIAL_RFID_H


#include <cstdio>
#include <string>

using namespace std;

class SerialRFID {

public:
    SerialRFID(int hw_rev);
    virtual ~SerialRFID();
    bool isEnabled() const;
    bool openDevice();
    bool activateRequest() const;
    bool setBeepOn() const;
    bool writeData(std::string data);
    std::string readOnce(int delay) const;

    bool waitForAnswer(std::string answer, int wait=10);
    bool waitForAnswer2(std::string answer, int wait=10);

private:

    static uint8_t calcCheckSum(uint8_t *buf, int len) ;
    std::string parseData(uint8_t* buf, int len) const;

    bool mDisabled;
    int mFd;
    string mPort;
};

#endif //DEVICEMANAGER_SERIAL_RFID_H
