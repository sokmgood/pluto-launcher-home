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
#include "serial-ble.h"
#include "gpio-handle.h"

#define MODEM_CTRL_RESET_GPIO

// Board Revision 2
#define REV2_RST_MODEM           GPIOG(9)
#define REV2_UART_RI_MODEM       GPIOG(5)
// Board Revision 1
#define REV1_RST_MODEM           GPIOH(11)
#define REV1_UART_RI_MODEM       GPIOH(10)
#define UART_PORT              "/dev/ttyS4"

#define LOCAL_TAG                     "[BLE:" UART_PORT "] "
#define CMD_MIFARE_CARD_ACTIVATE      0x20

//pthread_mutex_t serialrfid_mutex = PTHREAD_MUTEX_INITIALIZER;

SerialBLE::SerialBLE(int hw_rev)
    : mDisabled(false)
    , mFd(-1)
    , mPort(UART_PORT)
{
    // modem port
    if(mPort.empty())
        mPort = UART_PORT;
    LOGD(LOCAL_TAG "serial BLE port....[%s]\n", mPort.c_str());
}

SerialBLE::~SerialBLE() {
    if(mFd >= 0)
        close(mFd);
    mFd = -1;
}

bool SerialBLE::isEnabled() const
{
    return (!mDisabled);
}

bool SerialBLE::isOpen() const {
    return (mFd >= 0);
}

bool SerialBLE::openDevice()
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
    newtio.c_cflag = B115200 | CS8 | CLOCAL | CREAD; // 115200, 8bit
    newtio.c_lflag &= ~CSTOPB;            // 1 Stop Bit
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

uint8_t SerialBLE::calcCheckSum(uint8_t *buf, int len) {
    uint8_t checkSum  = 0;
    if(!buf) return checkSum;
    if(len <= 0) return checkSum;
    for(int i=0; i<len; i++) {
        checkSum += buf[i];
    }
    return checkSum;
}

bool SerialBLE::sendMsg(uint8_t* buf, int len) const
{
    if(mFd < 0) return false;
    char tmp[128] = {};
    if((write(mFd, buf, len) == len)) {
        for(int i=0; i<len; i++) {
            sprintf(tmp + (i*3), "%02x ", buf[i]);
        }
        LOGD(LOCAL_TAG "Write Data[%d] = [%s] OK\n", len, tmp);
        return true;
    }
    LOGD(LOCAL_TAG "failed to write\n");
    return false;
}

std::string SerialBLE::parseData(uint8_t* buf, int len) const {

    char target = 0x00;
    char buffer[128] = {0,};
    for (int i = 0; i < len; i++) {
        sprintf(buffer + (i * 3), "%02X ", buf[i]);
    }

    //LOGD(LOCAL_TAG "buf %d [%s]\n", len, buffer);

    if (!buf) {
        LOGE(LOCAL_TAG "buffer is null\n");
        return "";
    }
    if (len < 5 || buf[0] != 0x01) {
        LOGE(LOCAL_TAG "STX error [%02x] %d\n", buf[0], len);
        return "";
    }
    if (buf[1] != 0x52 && buf[1] != 0x4C) {
        LOGE(LOCAL_TAG "success ID check fail\n");
        return "";
    }
    if (buf[len - 1] != 0x07) {
        LOGE(LOCAL_TAG "ETX error");
        return "";
    }

    uint8_t checkSum = calcCheckSum(&buf[1], len - 3);
    if (buf[len - 2] != checkSum) {
        LOGE(LOCAL_TAG "check sum error 0x%x - expected 0x%x\n", buf[len - 2], checkSum);
        return "";
    }
    int packet_len = (buf[2] << 8) | buf[3];
    //LOGD(LOCAL_TAG "packet_len > 0 = %d\n", packet_len);
    if (packet_len > 0) {
        //LOGD(LOCAL_TAG "packet length = %d\n", packet_len);
        if (packet_len < 3 || len <= packet_len + 4) {
            LOGE(LOCAL_TAG "packet length too short %d \n", packet_len);
            return "";
        }
        int digit_len = (buf[2] << 8 ) | buf[3];
        //LOGD(LOCAL_TAG "digit length = %d\n", digit_len);
        memset(buffer, 0, 128);
        string res;

        // 첫 번째 바이트
        target = buf[4];
        sprintf(buffer, "%02X", buf[4]);
        strcat(buffer, ",");

        // 두 번째 바이트
        sprintf(buffer + 3, "%02X", buf[5]);
        strcat(buffer, ",");

        // 나머지 바이트들
        for (int i = 2; i < digit_len; i++) {
            sprintf(buffer + (3*i), "%02X", buf[4+i]);
            if (i < digit_len  - 1) {  // 마지막이 아니면 쉼표 추가
                strcat(buffer, ",");
            }
        }

        res.append(buffer); // ex) R,E,adfadsfad ( 카드번호)
        //LOGD(LOCAL_TAG "parseData %s", res.c_str());
        if( target == 0x52 || target == 0x42 ) {
            writeAck(target);
        }
        return res;

    } else if(buf[1] == 0x0a) {
        LOGD(LOCAL_TAG "card reader initiated.\n");
        setBeepOn();
    }
    return "";
}

bool SerialBLE::activateRequest() const {

    LOGD(LOCAL_TAG "activateRequest\n");

    int ret;
    uint8_t buf[64] = {0, };
    buf[0] = 0x02; // STX
    buf[1] = 0x0a; // Card Type All serial
    buf[2] = 0x00;
    buf[3] = 0x00;
    buf[4] = calcCheckSum(&buf[1], 3); // checksum
    buf[5] = 0x03; // ETX

    return sendMsg(buf, 6);
}

bool SerialBLE::writeAck(uint8_t target) const {

    LOGD(LOCAL_TAG "send Ack\n");

    int ret;
    uint8_t buf[64] = {0, };
    uint16_t  len = 3;
    buf[0] = 0x01; // STX
    buf[1] = 0x52; // Lobby
    buf[2] = (uint8_t)((len >> 8) & 0xFF);
    buf[3] = (uint8_t)(len & 0xFF);
    buf[4] = target; // target
    buf[5] = 0x41; // command
    buf[6] = 0x30; // data
    buf[7] = calcCheckSum(&buf[1], 6); // checksum
    buf[8] = 0x07; // ETX

    return sendMsg(buf, 9);;
}

bool SerialBLE::writeAlive() const {

    LOGD(LOCAL_TAG "sendAlive\n");

    int ret;
    uint8_t buf[64] = {0, };
    uint16_t  len = 3;
    buf[0] = 0x01; // STX
    buf[1] = 0x52; // Lobby
    buf[2] = (uint8_t)((len >> 8) & 0xFF);
    buf[3] = (uint8_t)(len & 0xFF);
    buf[4] = 0x41; // target
    buf[5] = 0x4C; // command
    buf[6] = 0x30; // data
    buf[7] = calcCheckSum(&buf[1], 6); // checksum
    buf[8] = 0x07; // ETX

    return sendMsg(buf, 9);
}

bool SerialBLE::writeData(std::string data) {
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


bool SerialBLE::setBeepOn() const {

    LOGD(LOCAL_TAG "send Ack\n");

    int ret;
    uint8_t buf[64] = {0, };
    buf[0] = 0x01; // STX
    buf[1] = 0x11; // ID
    buf[2] = 0x00;
    buf[3] = 0x00;
    buf[4] = calcCheckSum(&buf[1], 3); // checksum
    buf[5] = 0x03; // ETX

    return sendMsg(buf, 6);
}

std::string SerialBLE::readOnce(int delay) const {

    int ret = 0;
    int acc_index = 0;
    uint8_t accumulated[1024] = {0, };
    uint8_t buf[255] = {0, };
    struct pollfd fds[1];

    memset(fds, 0, sizeof(struct pollfd));
    fds[0].fd = mFd;
    fds[0].events = POLLIN;

    while(mFd >= 0 && !mDisabled) {
        bzero(buf, 255);
        ret = poll(fds, 1, delay);
        if(ret == -1 ) {
            LOGE(LOCAL_TAG "poll error\n");
            break;
        }
        else if(ret == 0) {
            //LOGE(LOCAL_TAG "timeout error [%d]\n", mFd);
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
        //LOGD(LOCAL_TAG "read acc_index....%d\n", acc_index);
        return parseData(accumulated, acc_index);
    }
    return "";
}

bool SerialBLE::writeCommand(int8_t *pArray, int length, std::string command)  {
    LOGD(LOCAL_TAG "sendCommand \n");

    if( length > 20 ) {
        LOGE(LOCAL_TAG "Data too long: %d bytes (max 20 bytes)\n", length);
        return false;
    }
    // 버퍼 크기 계산: 헤더(6바이트) + 데이터(length 바이트) + 체크섬(1바이트) + ETX(1바이트)
    uint16_t totalLength = 6 + length + 2;
    uint16_t packetLength = length + 2; // 명령어(1) + 데이터(length) + 타겟(1)

    uint8_t buf[128] = {0, }; // 충분한 크기의 버퍼 할당

    // 패킷 구성
    buf[0] = 0x01;                           // STX
    buf[1] = 0x52;                           // Lobby
    buf[2] = (uint8_t)((packetLength >> 8) & 0xFF); // 길이 상위 바이트
    buf[3] = (uint8_t)(packetLength & 0xFF);      // 길이 하위 바이트
    buf[4] = 0x42;                           // target
    //buf[5] = 0x53;                           // command
    buf[5] = command[0];

    // pArray의 데이터를 버퍼에 복사
    for (int i = 0; i < length; i++) {
        buf[6 + i] = (uint8_t)pArray[i];
    }

    // 체크섬 계산 (헤더부터 데이터까지)
    buf[6 + length] = calcCheckSum(&buf[1], 5 + length); // checksum
    buf[7 + length] = 0x07;

    return sendMsg(buf, 8+length);

}

