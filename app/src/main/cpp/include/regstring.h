
#ifndef REGSTRING_H
#define REGSTRING_H

#include <iostream>
#include <string>

using namespace std;

class RegString
{
public:
	RegString();
	bool serialize(char* param);
	uint32_t process();

	bool result;
	bool write_op;
	uint32_t address;
	uint32_t w_value;
	int bit_start;
	int bit_end;

private:	
	
	int equal;
	int brace_start;
	int brace_end;
	bool semi_colon;

	uint32_t read_reg();
	uint32_t write_reg();
	void print_binary(unsigned long value, int start_bit, int end_bit) const;
};

uint32_t read_reg32(uint32_t addr);
uint32_t write_reg32(uint32_t addr, uint32_t value);


#define IR_SENSOR_REG (0x05070084)

#endif //REGSTRING_H

