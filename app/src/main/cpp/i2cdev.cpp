
#include <stdio.h>
#include <string.h>

#include "i2cdev.h"

template<class T> class scoped_array
{
private:
	T * m_p;

public:
	explicit scoped_array(T * p = 0): m_p(p) {}
	~scoped_array() { if (m_p) delete[] m_p;	m_p=0;   }
    
	T * get() const  { return m_p; }
};  

////////////////////////////////////////////////
//
// helper
//
/**
	addr : i2c address
	wbuf : write buffer ( for I2C reg )
	wlen : write buffer len ( for 8 bit mode or 16 bit mode )
	rbuf : read buffer
	rlen : read buffer len
*/
int I2CDev::i2c_read(int fd, int i2c_addr, void *wbuf, int wlen, void *rbuf, int rlen) 
{
	struct i2c_msg msg[2];
	msg[0].addr = i2c_addr;
	msg[0].buf = (uint8_t*)wbuf;
	msg[0].len = wlen;
	msg[0].flags = 0;

	msg[1].addr = i2c_addr;
	msg[1].buf = (uint8_t*)rbuf;
	msg[1].len = rlen;
	msg[1].flags = I2C_M_RD;

	struct i2c_rdwr_ioctl_data data;
	data.msgs = (i2c_msg *)&msg;
	data.nmsgs = 2;

	int r = ioctl(fd, I2C_RDWR, &data);
	if ( r < 0 ) {
		LOGE("fail!, i2c_read() r=%d [%s]\n", r, strerror(errno));
		return -1;
	}
	return 0;
}

int I2CDev::i2c_write(int fd, int i2c_addr, void *buf, int len) 
{
	struct i2c_msg msg;
	msg.addr = i2c_addr;
	msg.buf = (__u8*)buf;
	msg.len = len;
	msg.flags = 0;
	
	struct i2c_rdwr_ioctl_data data;
	data.msgs  = (i2c_msg*)&msg;
	data.nmsgs = 1;

	int r = ioctl(fd, I2C_RDWR, &data);
	if ( r < 0 ) {
		LOGE("fail!, i2c_write() r=%d [%s]\n", r, strerror(errno));
		return -1;
	}

	return 0;
}

bool I2CDev::read_addr8(int i2c_addr, uint8_t reg, void *buf, int size)
{
	return 0 == i2c_read(fd(), i2c_addr, &reg, 1, buf, size);
}

uint32_t I2CDev::read_addr8(int i2c_addr, uint8_t reg)
{
	uint8_t val = 0;
	return (read_addr8(i2c_addr, reg, &val, 1) ? val : -1);	
}

bool I2CDev::read_addr16(int i2c_addr, uint16_t reg, void *buf, int size)
{
	uint8_t reg16[2] = { (uint8_t)(reg>>8), (uint8_t)(reg&0xff) };
	return 0 == i2c_read(fd(), i2c_addr, reg16, 2, buf, size);
}

uint32_t I2CDev::read_addr16(int i2c_addr, uint16_t reg)
{
	uint8_t val = 0;
	return (read_addr16(i2c_addr, reg, &val, 1) ? val : -1);
}	

bool I2CDev::write_addr8(int i2c_addr, uint8_t reg, const void *buf, int size)
{
	scoped_array<uint8_t> array(new uint8_t[size+1]);	
	uint8_t *p = array.get();
	*p = reg;
	memcpy(p+1, buf, size);
	return 0==i2c_write(fd(), i2c_addr, p, size+1);
}	

bool I2CDev::write_addr8(int i2c_addr, uint8_t reg, uint8_t val)
{
	return write_addr8(i2c_addr, reg, &val, 1);
}

bool I2CDev::write_addr16(int i2c_addr, uint16_t reg, const void *buf, int size)
{
	scoped_array<uint8_t> array(new uint8_t[size+2]);	
	uint8_t *p = array.get();
	p[0] = reg>>8;
	p[1] = reg&0xff;
	memcpy(p+2, buf, size);
	return 0==i2c_write(fd(), i2c_addr, p, size+2);
}	

bool I2CDev::write_addr16(int i2c_addr, uint16_t reg, uint8_t val)
{
	return write_addr16(i2c_addr, reg, &val, 1);
}



