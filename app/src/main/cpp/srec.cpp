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

#include <android/Log.h>
#include <cstring>
#include "common.h"
#include "srec.h"

using std::string;
using std::vector;


#define F_LOG ALOGV("%s, line: %d", __FUNCTION__, __LINE__);


/**
	@bried	SREC

http://en.wikipedia.org/wiki/SREC_(file_format)

An SREC format file consists of a series of ASCII records. All hexadecimal (hex) numbers are Big Endian. The records have the following structure:

1. Start code, one character, an S.
2. Record type, one digit, 0 to 9, defining the type of the data field.
3. Byte count, two hex digits, indicating the number of bytes (hex digit pairs) that follow in the rest of the record (in the address, data and checksum fields).
4. Address, four, six, or eight hex digits as determined by the record type for the memory location of the first data byte. The address bytes are arranged in big endian format.
5. Data, a sequence of 2n hex digits, for n bytes of the data.
6. Checksum, two hex digits - the least significant byte of ones' complement of the sum of the values represented by the two hex digit pairs for the byte count, address and data fields. For example:

Record	Description	Address Bytes	Data Sequence
S0		Block header	2			Yes
S1		Data sequence	2			Yes
S2		Data sequence	3			Yes
S3		Data sequence	4			Yes
S5		Record count	2			No
S7		End of block	4			No
S8		End of block	3			No
S9		End of block	2			No

ex)
S1137AF0 0A0A0D0000000000000000000000000061

S 1 13 7AF0 0A0A0D00000000000000000000000000 61
-                     Start Code
  -                   Record Type
    --                Bytes Count ( 0x13 = 19, address(2) + data(16) + checksum(1) )
       ----           Address
            --------------------------------      Data  ( 16 )
                                              --  Checksum
*/

struct srec_description
{
	const char *desc;
	int  addr_bytes;	
	bool has_data;		
};

static const srec_description s_desc[] = {
	{ "Block header",	2, true },	// S0
	{ "Data sequence",	2, true },	// S1
	{ "Data sequence",	3, true },	// S2
	{ "Data sequence",	4, true },	// S3
	{ 0, 0, false },	
	{ "Record count",	2, false },	// S5
	{ 0, 0, false },		
	{ "End of block",	4, false },	// S7
	{ "End of block",	3, false }, // S8
	{ "End of block",	2, false }, // S9
};


SREC::SREC()
{
	clear();
}

SREC::~SREC()
{
	clear();
}

void SREC::dump() const
{
}

void SREC::clear()
{
	m_record_type=-1;
	m_bytes_count=0;
	m_address=0;
	m_data.clear();
	m_checksum=0;

	m_line.clear();
	m_lineno = -1;
}

bool SREC::load(const char *line, int lineno)
{
	clear();
	if(!line) { LOGE("invalid param\n"); return false; };

	int size = strlen(line);
	if(size <= 1) { LOGE( "size erro\n"); return false; };
	
	//
	// check record type
	//
	const srec_description *desc = 0;
	int record_type = line[1]-'0';
	switch(record_type)	// record type
	{
	case 0:		case 1:		case 2:		case 3:
	case 5:		case 7:		case 8:		case 9:	
		desc = &s_desc[record_type];
		break;
	default:
		printf("%d: unexpected record-type=%d\n", lineno, line[1]-'0');
		printf("%s\n", line);
		return false;
	}

	//
	// check has data
	//
	if ( !desc->has_data )
	{
		//printf("   SKIP %3d: %s\n", lineno, line);
		m_record_type = record_type;
		// debug
		m_line = line;
		m_lineno = lineno;
		return true;
	}

	//
	// parse SREC
	//
	bool ok = false;
	int bytes_count = hex_to_int(line, 2, 2, &ok);
	if (!ok)
	{
	    LOGE("unexpected bytes_count [%d]:%s\n", lineno, line);
		return false;
	}
	
	int address     = hex_to_int(line, 4, desc->addr_bytes * 2, &ok);
	if (!ok)
	{
		LOGE("unexpected address [%d]:%s\n", lineno, line);
		return false;
	}

	//
	// calc real data count 
	//  : bytes_count = address(AC) + data(DC) + checksum(1)
	//  : real_data_count = bytes_count - AC - 1 
	//
	int real_data_cnt  = bytes_count - desc->addr_bytes - 1;

	//
	// make data buf
	// 
	int i = 4 + desc->addr_bytes * 2;	// data start
	int j = 0;
	for (j = 0; j < real_data_cnt ; i += 2, j++ )
	{
		uint8_t data = hex_to_int(line, i, 2, &ok);
		if(!ok) {
			LOGE("invalid conversion\n");
			return false; 
		};
		m_data.push_back(data);
	}

	int checksum = hex_to_int(line, j, 2, &ok);
	if(!ok) {
		LOGE("checksum error\n");
		return false; 
	};

	// TDOO : checksum.
	m_record_type = record_type;
	m_bytes_count = bytes_count;
	m_address = address;
	m_checksum = checksum;	

	// debug
	m_line = line;
	m_lineno = lineno;
	return true;
}

bool SREC::fromArray(const std::string *array, int len, vector<SREC> &srecs)
{
    srecs.clear();
    if(array == nullptr) return false;
    SREC rec;
    char line[max_line_size] = { 0,  };
    for(int line_no = 1; line_no <= len; ++line_no) {
        if(! rec.load(array[line_no-1].c_str(), line_no)) {
            LOGE("file load error\n");
            return false;
        }
        srecs.push_back(rec);
    }
    return true;
}


bool SREC::fromFile(const char *file, vector<SREC> &srecs)
{
	srecs.clear();
	
	fileptr fp(file, "r");
	if(!fp.is_valid()) {
		fprintf(stderr, "file open error\n");
		return false;
	}

	SREC rec;
	char line[max_line_size] = { 0,  };
	for(int lineno = 1; fgets(line, max_line_size-1, (FILE*)fp) != NULL ; ++lineno)
	{
		if(! rec.load(line, lineno)) {
			fprintf(stderr, "file load error\n");
			return false;
		}
		srecs.push_back(rec);
	}
	return true;
}

uint8_t ascii_to_nibble(char ascii) 
{
    if( 'a' <= ascii && ascii <= 'f' )
        return ascii - 'a'+10;
    else if( 'A' <= ascii && ascii <= 'F')
        return ascii -'A'+10;
    else if( '0' <= ascii && ascii <= '9' )
        return ascii - '0';
    else
		return 0xff;
}

int hex_to_int(const char *str, int cnt, bool *ok)
{
	if(!(cnt>0 && cnt<=8)) {
		fprintf(stderr, "error to convert\n");
		return -1;
	}
	int r=0;
	uint8_t nibble=0;
	for(const char *p = str ; cnt-- ; ++p)
	{	
		nibble = ascii_to_nibble(*p);
		if (nibble&0xF0)
		{
			if (ok) 
			{
				*ok = false;
			}
			return -1;
		}
		r = (r<<4 | nibble);
	}
	if (ok) *ok = true;
	return r;
}

int hex_to_int(const char *str, int pos, int cnt, bool *ok)
{
	return hex_to_int(str+pos, cnt, ok);
}

