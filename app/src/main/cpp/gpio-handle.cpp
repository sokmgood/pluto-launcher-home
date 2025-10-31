
#include <sys/ioctl.h>
#include <fcntl.h>
#include <cctype>
#include <cerrno>
#include <cstdio>
#include <cstdlib>
#include <cstring>
#include <unistd.h>
#include <vector>
#include <sys/poll.h>
#include <sys/types.h>
#include <sys/stat.h>
#include <cmath>
#include <android/Log.h>
#include <native-lib.h>

#include "common.h"
#include "gpio-handle.h"

#define INFRARED_DEV "/dev/pluto-prox"

#ifdef SAVE_GPIO_MAP
struct GpioMap {
    char name[5];
    int port;
    GpioMap(const char*_name, int _port) : port(_port) {
        memset(name, 0, 5);
        strncpy(name, _name, 4);
    };
};

static std::vector<GpioMap> sGpioMapList;
#endif

#define BUF_SIZE 8


static pthread_mutex_t callback_mutex = PTHREAD_MUTEX_INITIALIZER;
static int infrared_value = 0;

static const char* get_sysfs_export_path(int gpio_num)
{
    if(gpio_num > 0) {
        char value_path[128] = {};
        sprintf(value_path, "/sys/class/gpio/gpio%d/value", gpio_num);
        return strdup(value_path);
    }
    return nullptr;
}


int parse_gpio_name(const char* gpio) {
    int bank;
    int group;
    char * pEnd;
    int number;
    int x;
    int pin;

    if(!gpio) {
        LOGE("empty gpio name!\n");
        goto bail;
    }

    if(strlen(gpio) < 6) {
        LOGE("invalid gpio name! [%s]\n", gpio);
        goto bail;
    }

    if(strncmp(gpio, "gpio", 4) != 0 && gpio[5] != '_') {
        LOGE("gpio name must starts with 'gpio' (eg. gpio1_d4)\n");
        goto bail;
    }
    bank = tolower((int)gpio[4]);
    if(bank >= '0' && bank <= '4') {
        bank = bank - '0';
        group = tolower((int)gpio[6]) - 'a';
        if(group > 3) {
            LOGE("gpio group must be A ~ D\n");
            goto bail;
        }
        x = strtol((const char*)&gpio[7], &pEnd, 10);
        if(x > 7) {
            LOGE("invalid gpio number %d \n", x);
            goto bail;
        }
        number = group * 8 + x;
        pin = bank * 32 + number;
        LOGI("%s =  %d", gpio, pin);
        return pin;
    }
    else {
        LOGE("gpio name must starts with 'gpio0_a0' ~ 'gpio4_d7'\n");
    }
bail:
    return -1;
}

bool is_port_valid(int port)
{
    if(port < GPIOA(0) || port > GPIOO(32))
        return false;
    return true;
}

int write_gpio(int gpio, int value)
 {
    if(getEmulatorFlag()) return 0;
    int ret = 0;
    int fd = open(REG_DEV_NAME, O_RDWR);
    if(fd < 0) {
        LOGE("device open error [%s]", strerror(errno));
        return -1;
    }

    u_int32_t buf[4] = {};
    buf[0] = gpio;
    buf[1] = value;

    ret = ioctl(fd, GPIO_SET_VALUE, buf);
    if( ret < 0) {
        LOGE("[write_gpio] device ioctl error [%s]", strerror(errno));
    }

    close(fd);
    return ret;
}

int read_gpio(int gpio)
{
    if(getEmulatorFlag()) return 0;
    int ret = 0;
    int fd = open(REG_DEV_NAME, O_RDWR);
    if(fd < 0) {
        LOGE("device open error [%s]", strerror(errno));
        return -1;
    }

    u_int32_t buf[4] = {};
    buf[0] = gpio;
    buf[1] = 0;

    ret = ioctl(fd, GPIO_GET_VALUE, buf);
    if( ret < 0) {
        LOGE("[read_gpio] device ioctl error [%s]", strerror(errno));
    }

    close(fd);
    return ret;
}

int write_gpio_direction(int gpio, int direction)
{
    if(getEmulatorFlag()) return 0;
    int ret = 0;
    int fd = open(REG_DEV_NAME, O_RDWR);
    if(fd < 0) {
        //LOGE("device open error [%s]", strerror(errno));
        return -1;
    }

    u_int32_t buf[4] = {};
    buf[0] = gpio;
    buf[1] = direction;

    ret = ioctl(fd, GPIO_SET_DIRECTION, buf);
    if( ret < 0) {
        LOGE("device ioctl error [%s]", strerror(errno));
    }

    close(fd);
    return ret;
}

bool gpio_export(int gpio) {
    if(getEmulatorFlag()) return false;
#if 1
    int ret = 0;
    int fd = open(REG_DEV_NAME, O_RDWR);
    if(fd < 0) {
        //LOGE("device open error [%s]", strerror(errno));
        return -1;
    }
    u_int32_t buf[4] = {0, };
    buf[0] = gpio;
    ret = ioctl(fd, GPIO_EXPORT, buf);
    if( ret < 0) {
        LOGE("device ioctl error [%s]", strerror(errno));
    }

    close(fd);
    return (ret == 0);
#else
    char syscmd[256] = {};
    sprintf(syscmd, "echo %d  > /sys/class/gpio/export", gpio);
    system(syscmd);
    return true;
#endif
}

bool gpio_unexport(int gpio) {
    if(getEmulatorFlag()) return false;
#if 1
    int ret = 0;
    int fd = open(REG_DEV_NAME, O_RDWR);
    if(fd < 0) {
        //LOGE("device open error [%s]", strerror(errno));
        return -1;
    }
    u_int32_t buf[4] = {0, };
    buf[0] = gpio;
    ret = ioctl(fd, GPIO_UNEXPORT, buf);
    if( ret < 0) {
        LOGE("device ioctl error [%s]", strerror(errno));
    }

    close(fd);
    return (ret == 0);
#else
    char syscmd[256] = {};
    sprintf(syscmd, "echo %d  > /sys/class/gpio/unexport", gpio);
    system(syscmd);
    return true;
    return true;
#endif
}


static bool stopWatchingGpio  = false;
static bool stopWatchingInfrared = false;

typedef struct gpio_sensor_s {
    const char *sensor_name;
    const char *gpio_name;
    int gpio_number;
    int direction; //0: output, 1: input
    int value;
}gpio_sensor_t;

gpio_sensor_t gpio_sensors[] = {
        {"door_status", "gpio1_a6", 0, 1, -1},
        {"door_button", "gpio4_b6", 0, 1, -1},
        {"door_emgncy", "gpio4_b7", 0, 1, -1},
        {"door_o_auto", "gpio4_c0", 0, 0, -1},
};

#define NUM_SENSORS  sizeof(gpio_sensors) / sizeof(gpio_sensors[0])

void* gpio_sensor_poll_thread(void* arg) {
    int fd_count = 0, max_fd = 0;
    int n, i, j;
    int fds[NUM_SENSORS+1];
    struct timeval tv = {};
    fd_set readfds;
    char buf[BUF_SIZE] = {0,};

    FD_ZERO(&readfds);

    // NEW: 센서별 '첫 변화 이벤트 무시' 플래그
    //  - true  : 다음에 감지되는 "첫 변화"는 무시하고 값만 동기화
    //  - false : 평소대로 콜백 호출
    bool ignore_first_change[NUM_SENSORS] = {false};

    do {
        for (i = 0, j = 0; i < NUM_SENSORS; i++) {
            int num = parse_gpio_name(gpio_sensors[i].gpio_name);
            if (num > 0) {
                gpio_sensors[i].gpio_number = num;
                write_gpio_direction(num, gpio_sensors[i].direction);
                // NEW: 방향이 input이면 첫 변화 1회 무시 설정
                if ( gpio_sensors[i].direction == 1) {
                    ignore_first_change[i] = true;
                } else {
                    ignore_first_change[i] = false;
                }
                bool ok = gpio_export(num);
                if (ok) {
                    const char *path = get_sysfs_export_path(num);
                    if (path && access(path, F_OK) == F_OK) {
                        fds[j++] = open(path, O_RDONLY); // read only is fine
                        if (fds[i] >= 0) {
                            fd_count = std::max(max_fd, fds[i]);
                            max_fd = fds[i];
                            LOGI("accessing %s [%d]/%d", path, fds[i], fd_count);
                        } else {
                            LOGE("failed to open export path [%s]", path);
                            sleep(1);
                            break;
                        }
                    } else {
                        LOGE("failed to gpio sensor path not accessible [%s] %s", path, strerror(errno));
                        sleep(1);
                        break;
                    }
                } else {
                    LOGE("failed to export gpio sensor [%s]", gpio_sensors[i].gpio_name);
                    sleep(1);
                    break;
                }
            } else {
                LOGE("failed to get gpio number [%s]", gpio_sensors[i].gpio_name);
                sleep(1);
                break;
            }
        }
    }while(i != NUM_SENSORS);


    LOGD("starting gpio_sensor_poll_thread");
    while(!stopWatchingGpio) {
        FD_ZERO(&readfds);
        for(int i=0; i < NUM_SENSORS; i++) {
            lseek(fds[i], 0, SEEK_SET);
            FD_SET(fds[i], &readfds); //readfds 집합에 파일 디스크립터 fds[i]를 추가한다.
        }

        // waiting forever (timeout is useless)
        int ret = select(max_fd + 1, &readfds, nullptr,
                         nullptr, nullptr);

        if(ret == -1){
            perror("select error ");
            return nullptr;
        } else if(ret == 0) {
            LOGE("select timeout");
        } else if(ret > 0) {
            int value;
            char *endptr;
            for (int i = 0; i < NUM_SENSORS; i++) {
                //만약 fds[i]에 대해서 읽을 준비가 된 파일 디스크립터이면
                if (FD_ISSET(fds[i], &readfds)) {
                    if ((n = read(fds[i], buf, BUF_SIZE)) > 0) {
                        value = strtol(buf, &endptr, 10);
                        if (endptr != buf) {
                            if (gpio_sensors[i].value != value) {

                                // NEW: 첫 변화 무시 로직
                                if (ignore_first_change[i]) {
                                    // 첫 변화는 콜백 없이 내부 값만 동기화하고 플래그 해제
                                    LOGI("ignore first change (input) [%s]: %d -> %d",
                                         gpio_sensors[i].sensor_name,
                                         gpio_sensors[i].value, value);
                                    gpio_sensors[i].value = value;
                                    ignore_first_change[i] = false;
                                } else {
                                    LOGI("gpio status changed [%s] = %s", gpio_sensors[i].gpio_name, buf);
                                    pthread_mutex_lock(&callback_mutex);
                                    gpio_sensors[i].value = value;
                                    //sensorStatusChangedCallback(gpio_sensors[i].gpio_name, value);
                                    sensorStatusChangedCallback(gpio_sensors[i].sensor_name, value);
                                    pthread_mutex_unlock(&callback_mutex);
                                }
                            }
                        }
                        memset(buf, 0x00, BUF_SIZE);
                    }
                }
            }

            // since timeout is useless in this case, we must sleep manually
            usleep(50000); // 50ms
        }
    }

    for(int i=0; i<NUM_SENSORS; i++) {
        close(fds[i]);
    }
    LOGD("exiting gpio_watch_thread");
    return nullptr;
}

void * infrared_sensor_poll_thread(void* arg)
{
    struct pollfd pollfds[1];
    char buffer[16] = {};
    char *endptr;

    int fd = open(INFRARED_DEV, O_RDWR);
    if(fd < 0) {
        LOGE("error to open " INFRARED_DEV "(%s)\n", strerror(errno));
        goto bail;
    }

    pollfds[0].fd = fd;
    pollfds[0].events = POLLIN;

    LOGD("starting infrared_sensor_poll_thread");
    while(!stopWatchingInfrared) {
        int ret;
        memset(buffer, 0x00, 16);
        ret = poll(pollfds, 1, -1);
        if(ret == -1) {
            LOGE("poll : %s\n", strerror(errno));
            goto bail;
        }

        if(pollfds[0].revents & POLLIN) {
            ret = read(fd, buffer, 16);
            int val = strtol(buffer, &endptr, 10);
            if(endptr != buffer && val > 0) {
                val = val / 100;
                if(val == 1) val = 0; // value 1 does not mean anything..
                if(infrared_value != val) {
                    pthread_mutex_lock(&callback_mutex);
                    infrared_value = val;
                    //LOGI("[infrared] value = %d \n", infrared_value);
                    sensorStatusChangedCallback("infrared_sensor",
                                                infrared_value);
                    pthread_mutex_unlock(&callback_mutex);
                }
            }

        }
    }


bail:
    if(fd >= 0) {
        close(fd);
    }
    return nullptr;
}

void gpio_start_watching()
{
    pthread_t p_thread1, p_thread2;
    pthread_attr_t attr;
    struct sched_param param;
    pthread_attr_init (&attr);
    pthread_attr_getschedparam (&attr, &param);
    param.sched_priority = 0; // new
    pthread_attr_setschedparam(&attr, &param);
    stopWatchingGpio = false;
    stopWatchingInfrared = false;
    if(pthread_create(&p_thread1, &attr, gpio_sensor_poll_thread, nullptr)) {
        perror("creating thread 1 failed : ");
    }
    if(pthread_create(&p_thread2, &attr, infrared_sensor_poll_thread, nullptr)) {
        perror("creating thread 2 failed : ");
    }
    pthread_detach(p_thread1);
    pthread_detach(p_thread2);
}

void gpio_stop_watching() {
    stopWatchingGpio = true;
    stopWatchingInfrared = true;
}

int get_infrared_value() {
    return infrared_value;
}

