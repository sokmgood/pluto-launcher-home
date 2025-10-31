
#ifndef NATIVE_LIB_H
#define NATIVE_LIB_H

#include <string>

void sensorStatusChangedCallback(const char* sensor, int value);
void setNetworkAddress(std::string ip_address, std::string  netmask);

#endif //NATIVE_LIB_H