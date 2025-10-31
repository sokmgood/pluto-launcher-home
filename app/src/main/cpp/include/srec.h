

#ifndef AUDIO_SREC_H
#define AUDIO_SREC_H

#ifdef __cplusplus

#include <stdio.h>
#include <stdint.h>
#include <string>
#include <vector>

struct fileptr
{
	FILE *m_fp;

	fileptr() : m_fp(0) {}
	fileptr(const char *path, const char *mode) : m_fp(0) { open(path, mode); }
	~fileptr() { close(); }

	bool open(const char *path, const char *mode) {	m_fp = fopen(path, mode); return is_valid(); }
	bool close()
	{
		if (m_fp) 
		{
			if(fclose(m_fp)){
				fprintf(stderr, "file close error\n");
				return false;
			}
			m_fp=0; 
		} 
		return true; 
	}

	FILE *fp() { return m_fp; }
	operator FILE*()  { return m_fp; }
	operator bool() const { return is_valid(); }
	bool is_valid() const { return m_fp!=0; }	
};


/**
	@brief	SREC
	@code
	SrecVector srecs;
	PT_ASSERT_RET(SREC::fromFile(file, srecs), false);

	for(SrecVector::const_iterator it = srecs.begin() ; it != srecs.end() ; ++it)
	{
		const SREC &srec = *it;
		// do something ...
	}
	@endcode
	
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
class SREC
{
	enum {
		max_line_size = 1024
	};
public:	
	int m_record_type;
	int m_bytes_count;
	int	m_address;
	std::vector<uint8_t> m_data;		// real data. ( bytes_count - address-size - checksum )
	uint8_t  m_checksum;

	std::string   m_line;	// debug
	int 		  m_lineno;
	
public:
	SREC();
	~SREC();

	void clear();
	
	bool load(const char *line, int lineno = -1 /* for debug */ );
	bool is_valid() const { return m_record_type != -1; }

	static bool fromFile(const char *file, std::vector<SREC> &srecs);
    static bool fromArray(const std::string *array, int size, std::vector<SREC> &srecs);

	void dump() const; // TODO
};

typedef std::vector<SREC> SrecVector;


uint8_t ascii_to_nibble(char ascii);
int hex_to_int(const char *str, int cnt, bool *ok);
int hex_to_int(const char *str, int pos, int cnt, bool *ok);

#endif

#endif //AUDIO_SREC_H

