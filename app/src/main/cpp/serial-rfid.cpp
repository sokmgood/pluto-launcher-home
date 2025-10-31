/*
 * Copyright (c) 2022 SJSOFT.CO,LTD. All rights reserved.
 *
 * This source code is protected by Republic of Korea and International copyright laws.
 * Reproduction and distribution of the source code without written permission of
 * SJSOFT CO, LTD. is prohibited.
 *
 * 본 소스는 대한민국 저작권 법에 의해 보호를 받는 저작물 이므로
 * SJSOFT CO, LTD.의 허락 없이 무단 전재와 무단 복제를 엄금 합니다.
 *
 */
#include <cstdio>
#include <cctype>
#include <termios.h>
#include <sys/types.h>
#include <sys/stat.h>
#include <fcntl.h>
#include <cstring>
#include <cerrno>
#include <unistd.h>
#include <poll.h>

#include <cstdio>
#include <string>
#include <thread>
#include <chrono>
#include <fstream>
#include <sstream>
#include <string>
#include <android/Log.h>

#include "common.h"
#include "serial-rfid.h"
#include "gpio-handle.h"

#define MODEM_CTRL_RESET_GPIO

// Board Revision 2
#define REV2_RST_MODEM           GPIOG(9)
#define REV2_UART_RI_MODEM       GPIOG(5)
// Board Revision 1
#define REV1_RST_MODEM           GPIOH(11)
#define REV1_UART_RI_MODEM       GPIOH(10)
#define UART_PORT              "/dev/ttyS3"

#define LOCAL_TAG                     "[ RFID:" UART_PORT "]"
#define CMD_MIFARE_CARD_ACTIVATE      0x20

//pthread_mutex_t serialrfid_mutex = PTHREAD_MUTEX_INITIALIZER;

SerialRFID::SerialRFID(int hw_rev)
        : mDisabled(false)
        , mFd(-1)
        , mPort(UART_PORT)
{
    // modem port
    if(mPort.empty())
        mPort = UART_PORT;
    LOGD(LOCAL_TAG "serial RFID port....[%s]\n", mPort.c_str());
}

SerialRFID::~SerialRFID() {
    if(mFd >= 0)
        close(mFd);
    mFd = -1;
}

bool SerialRFID::isEnabled() const
{
    return (!mDisabled);
}

bool SerialRFID::openDevice()
{
    if(mDisabled)
        return false;

    mFd = open(mPort.c_str(), O_RDWR | O_NOCTTY | O_NONBLOCK);
    if(mFd < 0) {
        LOGE(LOCAL_TAG "open port [%s] - %s\n", mPort.c_str(), strerror(errno));
        return false;
    }

    struct termios newtio{};
    bzero(&newtio,sizeof(newtio));
    newtio.c_cflag = B38400 | CS8 | CLOCAL | CREAD;
    newtio.c_lflag &= ~(ICANON | ECHO | ECHOE | ISIG);
    newtio.c_iflag |= IGNPAR | IGNBRK | INPCK;
    /* Raw ouput */
    newtio.c_oflag &=~ OPOST;
    newtio.c_lflag = 0;

    newtio.c_cc[VINTR]	  = 0; /* Ctrl-c */
    newtio.c_cc[VQUIT]	  = 0; /* Ctrl-\ */
    newtio.c_cc[VERASE]   = 0; /* del */
    newtio.c_cc[VKILL]	  = 0; /* @ */
    newtio.c_cc[VEOF]	  = 0; /* Ctrl-d */
    //newtio.c_cc[VEOF]	  = 0;
    newtio.c_cc[VTIME]	  = 0; /* inter-character timer unused */
    newtio.c_cc[VMIN]	  = 0; /* blocking read until 2 character arrives */
    newtio.c_cc[VSWTC]	  = 0; /* '\0' */
    newtio.c_cc[VSTART]   = 0; /* Ctrl-q */
    newtio.c_cc[VSTOP]	  = 0; /* Ctrl-s */
    newtio.c_cc[VSUSP]	  = 0; /* Ctrl-z */
    newtio.c_cc[VEOL]	  = 0; /* '\0' */
    newtio.c_cc[VREPRINT] = 0; /* Ctrl-r */
    newtio.c_cc[VDISCARD] = 0; /* Ctrl-u */
    newtio.c_cc[VWERASE]  = 0; /* Ctrl-w */
    newtio.c_cc[VLNEXT]   = 0; /* Ctrl-v */
    newtio.c_cc[VEOL2]	  = 0; /* '\0' */
    tcflush(mFd, TCIFLUSH);
    tcsetattr(mFd, TCSANOW, &newtio);

    LOGD(LOCAL_TAG "Open Succeeded [%d]...!!!\n", mFd);
    return true;
}

uint8_t SerialRFID::calcCheckSum(uint8_t *buf, int len) {
    uint8_t checkSum  = 0;
    if(!buf) return checkSum;
    if(len <= 0) return checkSum;
    for(int i=0; i<len; i++) {
        checkSum += buf[i];
    }
    return checkSum;
}

std::string SerialRFID::parseData(uint8_t* buf, int len) const {

    char buffer[128] = {0,};
    for (int i = 0; i < len; i++) {
        sprintf(buffer + (i * 3), "%02x ", buf[i]);
    }

    LOGD(LOCAL_TAG "buf %d [%s]\n", len, buffer);

    if (!buf) {
        LOGE(LOCAL_TAG "buffer is null\n");
        return "";
    }
    if (len < 5 || buf[0] != 0x02) {
        LOGE(LOCAL_TAG "STX error [%02x] %d\n", buf[0], len);
        return "";
    }
    if (buf[2] != 0x1) {
        LOGE(LOCAL_TAG "success bit check fail\n");
        return "";
    }
    if (buf[len - 1] != 0x03) {
        LOGE(LOCAL_TAG "ETX error");
        return "";
    }

    uint8_t checkSum = calcCheckSum(&buf[1], len - 3);
    if (buf[len - 2] != checkSum) {
        LOGE(LOCAL_TAG "check sum error 0x%x - expected 0x%x\n", buf[len - 2], checkSum);
        return "";
    }
    int packet_len = buf[4];
    if (packet_len > 0) {
        //LOGD(LOCAL_TAG "packet length = %d\n", packet_len);
        if (packet_len < 3 || len <= packet_len + 4) {
            LOGE(LOCAL_TAG "packet length too short %d \n", packet_len);
            return "";
        }
        int digit_len = buf[5];
        //LOGD(LOCAL_TAG "digit length = %d\n", digit_len);
        memset(buffer, 0, 128);
        if (digit_len == 4 || digit_len == 7) {
            string result;
            for (int i = 0; i < digit_len; i++) {
                sprintf(buffer + (2*i), "%02x", buf[6+i]);
            }
            //LOGD(LOCAL_TAG "card detected = %s\n", buffer);
            return result.append(buffer);
        }
    } else if(buf[1] == 0x0a) {
        LOGD(LOCAL_TAG "card reader initiated.\n");
        setBeepOn();
    }
    return "";
}

bool SerialRFID::activateRequest() const {

    LOGD(LOCAL_TAG "activateRequest\n");

    int ret;
    uint8_t buf[64] = {0, };
    buf[0] = 0x02; // STX
    buf[1] = 0x0a; // Card Type All serial
    buf[2] = 0x00;
    buf[3] = 0x00;
    buf[4] = calcCheckSum(&buf[1], 3); // checksum
    buf[5] = 0x03; // ETX

    if((ret = write(mFd, buf, 6)) == 6) {
        LOGD(LOCAL_TAG "Write Data = [%02x %02x %02x %02x %02x %02x] OK\n", buf[0], buf[1], buf[2], buf[3], buf[4], buf[5]);
        return true;
    }
    LOGD(LOCAL_TAG "failed to write\n");
    return false;
}

bool SerialRFID::setBeepOn() const {

    LOGD(LOCAL_TAG "setBeepOn\n");

    int ret;
    uint8_t buf[64] = {0, };
    buf[0] = 0x02; // STX
    buf[1] = 0x11; // Buzzer beep On
    buf[2] = 0x00;
    buf[3] = 0x00;
    buf[4] = calcCheckSum(&buf[1], 3); // checksum
    buf[5] = 0x03; // ETX

    if((ret = write(mFd, buf, 6)) == 6) {
        LOGD(LOCAL_TAG "Write Data = [%02x %02x %02x %02x %02x %02x] OK\n", buf[0], buf[1], buf[2], buf[3], buf[4], buf[5]);
        return true;
    }
    LOGD(LOCAL_TAG "failed to write\n");
    return false;
}

bool SerialRFID::writeData(std::string data) {
    if(mFd >= 0 && !mDisabled) {
        char buf[255] = {0, };
        bzero(buf, 255);
        memcpy(buf, data.c_str(), data.length());
        buf[data.length()] = '\r'; // CR
        buf[data.length()+1] = '\0'; // EOF
        int ret;
        if((ret = write(mFd, buf, strlen(buf))) == (int)strlen(buf)) {
            //LOGD(LOCAL_TAG "Write Data = %s\n", buf);
            return true;
        }
        else {
            LOGE(LOCAL_TAG "write data failed [%s - ret : %d]\n", buf, ret);
        }
    }
    else {
        LOGE(LOCAL_TAG"File may not opened yet\n");
    }
    return false;
}

std::string SerialRFID::readOnce(int delay) const {

    int ret = 0;
    int acc_index = 0;
    uint8_t accumulated[1024] = {0, };
    uint8_t buf[255] = {0, };

    while(mFd >= 0 && !mDisabled) {
        bzero(buf, 255);
        struct pollfd fds[1];
        memset(fds, 0, sizeof(struct pollfd));
        fds[0].fd = mFd;
        fds[0].events = POLLIN;
        ret = poll(fds, 1, delay);
        if(ret == -1 ) {
            LOGE(LOCAL_TAG "poll error\n");
            break;
        }
        else if(ret == 0) {
            //LOGE(LOCAL_TAG "timeout error\n");
            //result = "Time Out";
            break;
        }
        else {
            if(fds[0].revents & POLLIN) {
                ret = read(mFd, buf, sizeof(buf)-1);
                if(ret < 0) {
                    if(errno != EAGAIN) {
                        LOGE(LOCAL_TAG "read failed....%s\n", strerror(errno));
                        break;
                    }
                }
                else {
                    int cnt = 0;
                    while(ret > 0) {
                        accumulated[acc_index++] = buf[cnt];
                        cnt++;
                        ret--;
                    }
                    break;
                }
            }
        }
    }
    if(acc_index > 0) {
        return parseData(accumulated, acc_index);
    }
    return "";
}

bool SerialRFID::waitForAnswer(std::string answer, int wait) {
    if(mDisabled)
        return true;

    int count = wait; // 300ms * 10 = 3 seconds.
    while(count > 0) {
        string data = readOnce(300);
        if(caseInSensStringCompare(data, answer)) {
            return true;
        }
        count--;
    };

    return false;
}

bool SerialRFID::waitForAnswer2(std::string answer, int wait) {
    if(mDisabled)
        return true;

    string data = "false data";
    bool found = false;
    int count = wait; // 300ms * 10 = 3 seconds.
    while(count > 0) {
        data = readOnce(100);
        if(!answer.empty() && data.find(answer) != std::string::npos) {
            found = true;
        }
        count--;
    };

    return found;
}
