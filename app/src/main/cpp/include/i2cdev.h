

#ifndef LIBI2CDEV_H
#define LIBI2CDEV_H

#include <stdio.h>
#include <stdint.h>
#include <sys/ioctl.h>
#include <unistd.h>
#include <fcntl.h>
#include <ctype.h>
#include <errno.h>
#include <string.h>
#include <linux/i2c.h>
#include <linux/i2c-dev.h>

#include "common.h"

#define I2C_DEV	 "/dev/i2c-1"

// Copied from library written by sjbyun..

class AutoFile
{
protected :
	int m_fd;

public :
	AutoFile(int fd=-1)
		:m_fd(fd) {
	}
	
	virtual ~AutoFile() { 
		close(); 
	}

	bool is_open() const  { 
		return m_fd>=0; 
	}

	operator bool() const { 
		return is_open(); 
	}

	int	fd() const { 
		return m_fd; 
	}
	void close() {	
		if (is_open())	{ 
			::close(m_fd);
			m_fd=-1; 
		} 
	}
};

class DeviceIO : public AutoFile
{
public :
	DeviceIO()
		: AutoFile() { 
		m_fd = -1;
	}
	
	DeviceIO(const char *name, int flags=O_RDWR) 
		: AutoFile() {
		m_fd = -1; 
		open(name, flags); 
	}

    virtual bool open(const char *name, int flags=O_RDWR) {
		if(is_open()) {
			LOGD("already opened\n");
			return true;
		}
	
		m_fd = ::open(name, flags);
		if (!is_open()) {
			LOGE("fail!,%s\n", strerror(errno));
			return false;
		}
		return true;
	}
};


class I2CDev : public DeviceIO
{
public :
	I2CDev()
		: DeviceIO() {
		// ?
	}
	I2CDev(const char *name, int flags=O_RDWR)
		: DeviceIO(name, flags) {
		// ?
	}	
	
	bool open(const char *name=I2C_DEV, int flags = O_RDWR) {
		return DeviceIO::open(name, flags); 
	}

	bool 	read_addr8(int i2c_addr, uint8_t reg, void *buf, int size);
	uint32_t read_addr8(int i2c_addr, uint8_t reg);
	bool 	read_addr16(int i2c_addr, uint16_t reg, void *buf, int size);
	uint32_t read_addr16(int i2c_addr, uint16_t reg);

	bool write_addr8(int i2c_addr, uint8_t reg, const void *buf, int size);
	bool write_addr8(int i2c_addr, uint8_t reg, uint8_t val);
	bool write_addr16(int i2c_addr, uint16_t reg, const void *buf, int size);
	bool write_addr16(int i2c_addr, uint16_t reg, uint8_t val);

	static int i2c_read(int fd, int i2c_addr, void *wbuf, int wlen, void *rbuf, int rlen);
	static int i2c_write(int fd, int i2c_addr, void *buf, int len) ;
};


#endif //LIBI2CDEV_H


