
#include <sys/ioctl.h>
#include <arpa/inet.h>
#include <net/if.h>
#include <string.h>

#include "common.h"

void setNetworkAddress(std::string ip_address, std::string  netmask) {

    struct ifreq ifr;
    const char * hw_name = "eth0";
    int fd = socket(PF_INET, SOCK_DGRAM, IPPROTO_IP);
    if(fd < 0) {
        LOGE("failed to open socket [%s]\n", strerror(errno));
        return;
    }
    strncpy(ifr.ifr_name, hw_name, IFNAMSIZ);

    ifr.ifr_addr.sa_family = AF_INET;
    struct sockaddr_in* addr = (struct sockaddr_in*)&ifr.ifr_addr;
    inet_pton(AF_INET, ip_address.c_str(), &addr->sin_addr);
    if(ioctl(fd, SIOCSIFADDR, &ifr) < 0) {
        LOGE("failed to set SIOCSIFADDR [%s]\n", strerror(errno));
        return;
    }

    inet_pton(AF_INET, netmask.c_str(), &addr->sin_addr);
    if(ioctl(fd, SIOCSIFNETMASK, &ifr) < 0) {
        LOGE("failed to set SIOCSIFNETMASK [%s]\n", strerror(errno));
        return;
    }

    if(ioctl(fd, SIOCGIFFLAGS, &ifr) < 0) {
        LOGE("failed to get flags\n");
        return;
    }
    strncpy(ifr.ifr_name, hw_name, IFNAMSIZ);
    ifr.ifr_flags |= (IFF_UP | IFF_RUNNING);

    if(ioctl(fd, SIOCSIFFLAGS, &ifr) < 0) {
        LOGE("failed to set flags [%s]\n", strerror(errno));
        return;
    }

    LOGD("network setting done for eth0\n");
}