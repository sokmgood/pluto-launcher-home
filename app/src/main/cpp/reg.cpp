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
#include <cstdlib>
#include <unistd.h>
#include <cstring>
#include <cerrno>
#include <csignal>
#include <fcntl.h>
#include <cctype>
#include <termios.h>
#include <sys/types.h>
#include <sys/mman.h>
#include <cmath>

#include "common.h"
#include "regstring.h"

uint32_t read_reg32(uint32_t addr)
{
	uint32_t ret = 0;
	int fd = open(REG_DEV_NAME, O_RDWR);
	if(fd < 0) {
		//LOGE("device open error [%s]\n", strerror(errno));
		return -1;
	}

	unsigned long buf[4] = {0, };
	buf[0] = addr;
	
	ret = (uint32_t)ioctl(fd, READ_IO_ADDR, buf);

	close(fd);
	return ret;
}

uint32_t write_reg32(uint32_t addr, uint32_t value)
{
	uint32_t ret = 0;
	int fd = open(REG_DEV_NAME, O_RDWR);
	if(fd < 0) {
		//LOGE("device open error [%s]\n", strerror(errno));
		return -1;
	}

	unsigned long buf[4] = {0, };
	buf[0] = addr;
	buf[1] = value;
	
	ret = (uint32_t)ioctl(fd, WRITE_IO_ADDR, buf);

	close(fd);
	return ret;
}


/*************************************************************************/
/*************************************************************************/
/*************************************************************************/
/*************************************************************************/
/*************************************************************************/


RegString::RegString() {
	result = false;
	write_op = false;
	semi_colon = false;
	equal = -1;
	brace_start = -1;
	brace_end = -1;
	address = 0;
	bit_start = 0;
	bit_end = 31;
	w_value = 0;
}

bool RegString::serialize(char* param) {
	string str(param);
	string addr_part;
	string bits_start;
	string bits_end;
	string write_val;
	int index = 0;
	char* idx;
	
	brace_start = -1;
	brace_end = -1;
	
	for ( string::iterator it=str.begin(); it!=str.end(); ++it, index++) {
		if(*it == '=') {
			if(write_op == false) {
				write_op = true;
				equal = index;
			}
			else {
				printf("you cannot have more than one '='.\n");
				return false;
			}
		}
		else if(*it == '[') {
			brace_start = index;
		}
		else if(*it == ']') {
			if(brace_start < 0) {
				printf("you need to  start with '['.\n");
				return false;
			}
			brace_end = index;
		}
		else {
			if(equal ==-1 && brace_start == -1 && brace_end == -1) {
				addr_part += *it;
			}
			else if(brace_start > 0 && brace_end < 0) {
				// this is inside braces
				if(*it == ':') {
					semi_colon = true;
				}
				else {
					if(semi_colon == false)
						bits_start += *it;
					else
						bits_end += *it;
				}
			}
			else if(equal > 0 && brace_start > 0 && brace_end > 0 ) {
				write_val += *it;
			}
			else if(equal > 0 && brace_start < 0 && brace_end < 0) {
				write_val += *it;
			}
		}
	}

	address = strtol(addr_part.c_str(),&idx, 16 );
	//printf("ADDRESS = 0x%08x\n", address);
	if(brace_start > 0 && brace_end > 0 && bits_start.length()) { 
		bit_start = strtol(bits_start.c_str(), &idx, 10);
		//printf("START BIT = 0x%02x\n", bit_start);
		if(semi_colon) {
			bit_end = strtol(bits_end.c_str(), &idx, 10);
			//printf("END BIT = 0x%02x\n", bit_end);
		}
		else {
			bit_end = bit_start;
			//printf("END BIT = 0x%02x\n", bit_start);
		}
	}

	if(bit_start > bit_end) {
		// we need to swap
		int _bit_end = bit_end;
		bit_end = bit_start;
		bit_start = _bit_end;
	}

	
	if(equal > 0 && write_val.length() > 0) {
		w_value = strtol(write_val.c_str(), &idx, 16);
		//printf("WRITE VALUE = 0x%08x\n", w_value);
	}

	//printf("> start=%d, end=%d, op=%s [%d]\n", bit_start, bit_end, write_op ? "read":"write", w_value);

	if(address > UINT32_MAX || w_value > UINT32_MAX) {
		LOGE("Wrong address value");
		result = false;
	}
	else { 
		result = true;
	}

	return result;
}


uint32_t RegString::process()
{
	if(write_op) {
		return write_reg();
	}
	return read_reg();
}

uint32_t RegString::read_reg()
{
	uint32_t val  = read_reg32(address);
	print_binary(val, bit_start, bit_end);
	return val;
}

uint32_t RegString::write_reg()
{
	uint32_t val;
	int max_bit = std::max(bit_start, bit_end);
	int min_bit = std::min(bit_start, bit_end);
	if(max_bit >= 0 && min_bit >= 0) {
		 val  = read_reg32(address);
		 int clear_bits = 0;
		 for(int k=min_bit; k<= max_bit; k++) {
			 clear_bits |= (1 << k);
		 }
		 val &= ~(clear_bits);
		 val |= (w_value << min_bit);
		 //printf("> min=%d, max=%d, w_value=0x%x\n", min_bit, max_bit, w_value);
		unsigned long temp = write_reg32(address, val);
		print_binary(temp, bit_start, bit_end);
	}
	else {
		//printf("> min=%d, max=%d, w_value=0x%x\n", min_bit, max_bit, w_value);
		val = write_reg32(address, w_value);
		print_binary(val, bit_start, bit_end);
	}
	
	return val;
}



void RegString::print_binary(unsigned long value, int start_bit, int end_bit) const
{
	int max_bit = std::max(start_bit, end_bit);
	int min_bit = std::min(start_bit, end_bit);

	u_long org_value = value;
	if(max_bit >= 0 && min_bit >= 0) {
		int bits =  1;
		for(int k=0; k<=(max_bit - min_bit); k++) {
			bits |= (1 << k);
		}
		//printf("%x\n", bits);
        u_long val = (value >> min_bit) & (bits);
		LOGD("0x%08x[%d:%d] = 0x%lx (0x%08lx)",address, min_bit, max_bit, val, org_value);
	}
	else {
        LOGD("0x%08x[0:31] = 0x%08lx\n", address, org_value );
	}

	std::string regValue;
	for(int i=31; i>=0; --i) {
		if(i >= min_bit && i <= max_bit)
            regValue.append("-");
		else
            regValue.append(" ");
		if(i%4==0) {
            regValue.append(" ");
		}
	}
    regValue.append(" \n");
	for(int i=31; i>=0; --i) {
        regValue.append("%d", ((org_value >> i) & 1));
		if(i%4==0) {
            regValue.append(" ");
		}
	}
    LOGD("%s ", regValue.c_str());
    LOGD("  28   24   20   16   12    8    4    0\n");
}
