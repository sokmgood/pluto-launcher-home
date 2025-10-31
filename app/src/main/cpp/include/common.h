
#ifndef __HWCONTROL_COMMON_H__
#define __HWCONTROL_COMMON_H__


#define MAX_STR	4096 // 4K
#ifndef ENABLE_DEBUG
#define ENABLE_DEBUG    true
#endif

#include <cctype>
#include <iostream>
#include <string>
#include <android/Log.h>
#include <sys/ioctl.h>

#define REG_DEV_NAME 	"/dev/regedit"

static int commonEmulatorFlag = 0;
inline void setEmulatorFlag(int flag) {
	commonEmulatorFlag = flag;
}
inline int getEmulatorFlag() {
	return commonEmulatorFlag;
}

enum AUDIO_PATH_CMD
{
	CXNT_AUDIO_PATH_UNKNOWN = 0,
	CXNT_AUDIO_PATH_NORMAL,
	CXNT_AUDIO_PATH_DOOR1_NORMAL,
	CXNT_AUDIO_PATH_DOOR2_NORMAL,
	CXNT_AUDIO_PATH_SUBPH_NORMAL,
	CXNT_AUDIO_PATH_DOOR1_SUBPH,
	CXNT_AUDIO_PATH_DOOR2_SUBPH,
	CXNT_AUDIO_PATH_DOOR1_MELODY,
	CXNT_AUDIO_PATH_DOOR2_MELODY,
};


struct ioctl_info{
    u_int32_t ubuffer[4];
};

#define	IOCTL_MAGIC         'R'

#define READ_IO_ADDR		_IOWR(IOCTL_MAGIC, 0x2 ,struct ioctl_info)
#define WRITE_IO_ADDR		_IOWR(IOCTL_MAGIC, 0x3 ,struct ioctl_info)
#define GPIO_GET_DIRECTION	_IOWR(IOCTL_MAGIC, 0x4 ,struct ioctl_info)
#define GPIO_SET_DIRECTION	_IOWR(IOCTL_MAGIC, 0x5 ,struct ioctl_info)
#define GPIO_GET_VALUE		_IOWR(IOCTL_MAGIC, 0x6 ,struct ioctl_info)
#define GPIO_SET_VALUE		_IOWR(IOCTL_MAGIC, 0x7 ,struct ioctl_info)
#define GPIO_EXPORT			_IOWR(IOCTL_MAGIC, 0x8 ,struct ioctl_info)
#define GPIO_UNEXPORT		_IOWR(IOCTL_MAGIC, 0x9 ,struct ioctl_info)
#define ENABLE_TVOUT		_IOWR(IOCTL_MAGIC, 0xA ,struct ioctl_info)
#define DISABLE_TVOUT		_IOWR(IOCTL_MAGIC, 0xB ,struct ioctl_info)
#define ENABLE_TVE0			_IOWR(IOCTL_MAGIC, 0xC ,struct ioctl_info)
#define DISABLE_TVE0		_IOWR(IOCTL_MAGIC, 0xD ,struct ioctl_info)
#define SEND_SIGNAL_PID		_IOWR(IOCTL_MAGIC, 0xE ,struct ioctl_info)


#define	MEM_ALIGNMENT_SIZE 	0x10000
#define TAG "Pluto/Device"

#define LOGE(...) do { \
	if(getEmulatorFlag()) break; \
	__android_log_print(ANDROID_LOG_ERROR,    TAG, __VA_ARGS__); \
} while(0)

#define LOGW(...) do { \
    if(getEmulatorFlag()) break; \
	__android_log_print(ANDROID_LOG_WARN,     TAG, __VA_ARGS__); \
} while(0)

#define LOGI(...) do { \
    if(getEmulatorFlag()) break; \
	__android_log_print(ANDROID_LOG_INFO,     TAG, __VA_ARGS__); \
} while(0)

#define LOGD(...) do { \
    if(getEmulatorFlag()) break; \
	__android_log_print(ANDROID_LOG_DEBUG, 		TAG, __VA_ARGS__); \
} while(0)

#define LOGV(...) do { \
    if(getEmulatorFlag()) break; \
	__android_log_print(ANDROID_LOG_VERBOSE,     TAG, __VA_ARGS__); \
} while(0)

inline bool compareChar(char & c1, char & c2)
{
	if (c1 == c2)
		return true;
	else if (std::toupper(c1) == std::toupper(c2))
		return true;
	return false;
}

inline bool caseInSensStringCompare(std::string & str1, std::string &str2)
{
	return ( (str1.size() == str2.size() ) &&
			 std::equal(str1.begin(), str1.end(), str2.begin(), &compareChar) );
}

inline int getBitFrom(unsigned char src, int start_bit, int end_bit) {
	int max_bit = std::max(start_bit, end_bit);
	int min_bit = std::min(start_bit, end_bit);
	if(max_bit >= 0 && min_bit >= 0) {
        unsigned char bits =  1;
		for(int k=0; k<=(max_bit - min_bit); k++) { bits |= (1 << k);}
		unsigned char val = (src >> min_bit) & (bits);
		//LOGD("0x%02x[%d:%d] = 0x%02x",src, min_bit, max_bit, val);
		return val;
	}
	return src;
}
#endif //__HWCONTROL_COMMON_H__