
#ifndef SMARTHOMECOREAPP_UART_H
#define SMARTHOMECOREAPP_UART_H

#include <termios.h>

typedef enum _UartDataBits {
    DATABITS_5 = 5,
    DATABITS_6 = 6,
    DATABITS_7 = 7,
    DATABITS_8 = 8
}UartDataBits;

typedef enum _UartParity {
    PARITY_NONE = 0,
    /** Odd parity. */
    PARITY_ODD = 1,
    /** Even parity. */
    PARITY_EVEN = 2,
    /** Mark parity. */
    PARITY_MARK = 3,
    /** Space parity. */
    PARITY_SPACE = 4,
}UarParity;

typedef enum _UartStopBits {
    /** 1 stop bit. */
    STOPBITS_1 = 1,
    /** 1.5 stop bits. */
    STOPBITS_1_5 = 3,
    /** 2 stop bits. */
    STOPBITS_2 = 2,
}UartStopBits;

static inline int getBaudRate(int baudRate) {
    switch(baudRate) {
        case 1200: return B1200;
        case 2400: return B2400;
        case 4800: return B4800;
        case 9600: return B9600;
        case 19200: return B19200;
        case 38400: return B38400;
        case 57600: return B57600;
        case 115200: return B115200;
    }
    return -1;
}



#endif //SMARTHOMECOREAPP_UART_H
